package com.bastiensabos.betterhusband.feature.ideas

import com.bastiensabos.betterhusband.data.repository.DuoSession
import com.bastiensabos.betterhusband.data.repository.FakeDuoRepository
import com.bastiensabos.betterhusband.data.repository.FakeIdeaRepository
import com.bastiensabos.betterhusband.domain.model.GiftStage
import com.bastiensabos.betterhusband.domain.model.IdeaCategory
import com.bastiensabos.betterhusband.testutil.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class IdeasViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()

    private val repository = FakeIdeaRepository()

    private val duo = FakeDuoRepository()

    // Créé au premier usage, donc après MainDispatcherRule : sinon viewModelScope part sur un autre Main.
    private val viewModel by lazy { IdeasViewModel(repository, duo) }

    /** Garde le flux actif (WhileSubscribed) pendant le test. */
    private fun TestScope.collectState() {
        backgroundScope.launch { viewModel.uiState.collect {} }
        // advanceUntilIdle() ne lance pas le travail de fond quand rien d'autre n'attend : runCurrent() si.
        runCurrent()
        advanceUntilIdle()
    }

    @Test
    fun `shows the empty state when the notebook is empty`() =
        runTest {
            collectState()

            assertThat(viewModel.uiState.value.list).isEqualTo(IdeasListState.Empty)
        }

    @Test
    fun `offers the wishes only once a duo is joined`() =
        runTest {
            collectState()
            assertThat(viewModel.uiState.value.wishesAvailable).isFalse()

            duo.state.value = DuoSession("duo-1", "me", ended = false)
            advanceUntilIdle()

            assertThat(viewModel.uiState.value.wishesAvailable).isTrue()
        }

    @Test
    fun `quick capture saves the idea, clears the field and keeps the category`() =
        runTest {
            collectState()

            viewModel.onDraftChange("Pivoines")
            viewModel.onDraftCategoryChange(IdeaCategory.OUTING)
            viewModel.onAdd()
            advanceUntilIdle()

            assertThat(
                repository.state.value
                    .single()
                    .text,
            ).isEqualTo("Pivoines")
            assertThat(
                repository.state.value
                    .single()
                    .category,
            ).isEqualTo(IdeaCategory.OUTING)
            assertThat(viewModel.uiState.value.draft).isEmpty()
            assertThat(viewModel.uiState.value.draftCategory).isEqualTo(IdeaCategory.OUTING)
        }

    @Test
    fun `a blank draft cannot be added`() =
        runTest {
            collectState()

            viewModel.onDraftChange("   ")
            viewModel.onAdd()
            advanceUntilIdle()

            assertThat(viewModel.uiState.value.canAdd).isFalse()
            assertThat(repository.state.value).isEmpty()
        }

    @Test
    fun `filter keeps only the chosen category`() =
        runTest {
            repository.add("Pivoines", IdeaCategory.GIFT)
            repository.add("Resto", IdeaCategory.OUTING)
            collectState()

            viewModel.onFilterChange(IdeaCategory.OUTING)
            advanceUntilIdle()

            val ready = viewModel.uiState.value.list as IdeasListState.Ready
            assertThat(ready.items.map { it.text }).containsExactly("Resto")

            viewModel.onFilterChange(IdeaCategory.ATTENTION)
            advanceUntilIdle()
            assertThat((viewModel.uiState.value.list as IdeasListState.Ready).items).isEmpty()
        }

    @Test
    fun `toggling done updates the idea`() =
        runTest {
            val id = repository.add("Pivoines", IdeaCategory.GIFT)
            collectState()

            viewModel.onToggleDone(id, true)
            advanceUntilIdle()

            assertThat(
                repository.state.value
                    .single()
                    .done,
            ).isTrue()
        }

    @Test
    fun `editing saves changes, delete removes, dismiss discards`() =
        runTest {
            val id = repository.add("Resto", IdeaCategory.OUTING)
            collectState()

            viewModel.onEdit(repository.state.value.single())
            viewModel.onEditorTextChange("Resto italien")
            viewModel.onEditorCategoryChange(IdeaCategory.ATTENTION)
            viewModel.onSaveEditor()
            advanceUntilIdle()
            assertThat(
                repository.state.value
                    .single()
                    .text,
            ).isEqualTo("Resto italien")
            assertThat(
                repository.state.value
                    .single()
                    .category,
            ).isEqualTo(IdeaCategory.ATTENTION)
            assertThat(viewModel.uiState.value.editor).isNull()

            viewModel.onEdit(repository.state.value.single())
            viewModel.onEditorTextChange("Brouillon")
            viewModel.onDismissEditor()
            advanceUntilIdle()
            assertThat(
                repository.state.value
                    .single()
                    .text,
            ).isEqualTo("Resto italien")

            viewModel.onEdit(repository.state.value.single())
            viewModel.onDeleteEditor()
            advanceUntilIdle()
            assertThat(repository.state.value.none { it.id == id }).isTrue()
            assertThat(viewModel.uiState.value.editor).isNull()
        }

    @Test
    fun `a deleted idea comes back as it was with undo`() =
        runTest {
            val id = repository.add("Pivoines", IdeaCategory.GIFT)
            repository.setDone(id, true)
            val before = repository.state.value.single()
            collectState()

            viewModel.onEdit(before)
            viewModel.onDeleteEditor()
            advanceUntilIdle()
            assertThat(repository.state.value).isEmpty()
            assertThat(viewModel.uiState.value.undo).isNotNull()

            viewModel.onUndo()
            advanceUntilIdle()

            assertThat(repository.state.value).containsExactly(before)
            assertThat(viewModel.uiState.value.undo).isNull()
        }

    @Test
    fun `once the undo banner is gone the deletion stays`() =
        runTest {
            repository.add("Resto", IdeaCategory.OUTING)
            collectState()
            viewModel.onEdit(repository.state.value.single())
            viewModel.onDeleteEditor()
            advanceUntilIdle()

            viewModel.onUndoDismissed()
            viewModel.onUndo()
            advanceUntilIdle()

            assertThat(repository.state.value).isEmpty()
            assertThat(viewModel.uiState.value.undo).isNull()
        }

    @Test
    fun `marking a gift bought keeps its hiding place, a second tap undoes it`() =
        runTest {
            val id = repository.add("Montre", IdeaCategory.GIFT)
            repository.setGift(id, bought = false, hidingPlace = null)
            collectState()

            viewModel.onToggleBought(repository.state.value.single())
            advanceUntilIdle()
            assertThat(
                repository.state.value
                    .single()
                    .giftStage,
            ).isEqualTo(GiftStage.BOUGHT)

            viewModel.onToggleBought(repository.state.value.single())
            advanceUntilIdle()
            assertThat(
                repository.state.value
                    .single()
                    .giftStage,
            ).isEqualTo(GiftStage.TO_BUY)
        }

    @Test
    fun `the editor saves where a bought gift is hidden`() =
        runTest {
            repository.add("Montre", IdeaCategory.GIFT)
            collectState()

            viewModel.onEdit(repository.state.value.single())
            viewModel.onEditorBoughtChange(true)
            viewModel.onEditorHidingPlaceChange("Armoire du haut")
            viewModel.onSaveEditor()
            advanceUntilIdle()

            val idea = repository.state.value.single()
            assertThat(idea.giftStage).isEqualTo(GiftStage.BOUGHT)
            assertThat(idea.hidingPlace).isEqualTo("Armoire du haut")
            assertThat(viewModel.uiState.value.editor).isNull()
        }

    @Test
    fun `an idea that is no longer a gift drops its tracking`() =
        runTest {
            val id = repository.add("Montre", IdeaCategory.GIFT)
            repository.setGift(id, bought = true, hidingPlace = "Garage")
            collectState()

            viewModel.onEdit(repository.state.value.single())
            advanceUntilIdle()
            assertThat(
                viewModel.uiState.value.editor
                    ?.hidingPlace,
            ).isEqualTo("Garage")
            viewModel.onEditorCategoryChange(IdeaCategory.OUTING)
            viewModel.onSaveEditor()
            advanceUntilIdle()

            val idea = repository.state.value.single()
            assertThat(idea.boughtAt).isNull()
            assertThat(idea.hidingPlace).isNull()
        }
}

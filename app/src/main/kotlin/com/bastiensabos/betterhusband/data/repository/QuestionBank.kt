package com.bastiensabos.betterhusband.data.repository

import android.content.Context
import com.bastiensabos.betterhusband.R
import com.bastiensabos.betterhusband.domain.QuestionTheme
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton

/** Questions pour se découvrir (`res/values/questions.xml`), une liste par [QuestionTheme]. Rien n'est stocké. */
interface QuestionBank {
    fun questions(theme: QuestionTheme): List<String>
}

@Singleton
class ResourceQuestionBank
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : QuestionBank {
        override fun questions(theme: QuestionTheme): List<String> =
            context.resources
                .getStringArray(
                    when (theme) {
                        QuestionTheme.LIGHT -> R.array.questions_light
                        QuestionTheme.MEMORIES -> R.array.questions_memories
                        QuestionTheme.FUTURE -> R.array.questions_future
                        QuestionTheme.DEEP -> R.array.questions_deep
                        QuestionTheme.US -> R.array.questions_us
                    },
                ).toList()
    }

@Module
@InstallIn(SingletonComponent::class)
abstract class QuestionBankModule {
    @Binds
    abstract fun bindQuestionBank(impl: ResourceQuestionBank): QuestionBank
}

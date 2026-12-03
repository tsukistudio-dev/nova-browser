package dev.tsukistudio.nova.browser

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoSession

/**
 * One pending web-page prompt. The ViewModel/screen completes [result]
 * with the prompt's confirm/dismiss value when the user answers.
 */
sealed class PromptRequest {
    abstract val title: String?
    abstract val message: String?
    abstract val result: GeckoResult<GeckoSession.PromptDelegate.PromptResponse>

    abstract fun dismiss()

    class Alert(override val title: String?, override val message: String?, val p: GeckoSession.PromptDelegate.AlertPrompt, override val result: GeckoResult<GeckoSession.PromptDelegate.PromptResponse>) : PromptRequest() {
        fun ok() = result.complete(p.dismiss())
        override fun dismiss() = ok()
    }

    class Confirm(override val title: String?, override val message: String?, val p: GeckoSession.PromptDelegate.ButtonPrompt, override val result: GeckoResult<GeckoSession.PromptDelegate.PromptResponse>) : PromptRequest() {
        fun ok() = result.complete(p.confirm(GeckoSession.PromptDelegate.ButtonPrompt.Type.POSITIVE))
        override fun dismiss() = result.complete(p.confirm(GeckoSession.PromptDelegate.ButtonPrompt.Type.NEGATIVE))
    }

    class Text(override val title: String?, override val message: String?, val default: String, val p: GeckoSession.PromptDelegate.TextPrompt, override val result: GeckoResult<GeckoSession.PromptDelegate.PromptResponse>) : PromptRequest() {
        fun ok(value: String) = result.complete(p.confirm(value))
        override fun dismiss() = result.complete(p.dismiss())
    }

    class Auth(override val title: String?, override val message: String?, val user: String, val pass: String, val p: GeckoSession.PromptDelegate.AuthPrompt, override val result: GeckoResult<GeckoSession.PromptDelegate.PromptResponse>) : PromptRequest() {
        fun ok(u: String, pw: String) = result.complete(p.confirm(u, pw))
        override fun dismiss() = result.complete(p.dismiss())
    }

    class Choice(override val title: String?, override val message: String?, val options: List<String>, val p: GeckoSession.PromptDelegate.ChoicePrompt, override val result: GeckoResult<GeckoSession.PromptDelegate.PromptResponse>) : PromptRequest() {
        fun pick(index: Int) {
            val choices = p.choices
            if (choices != null && index in choices.indices) result.complete(p.confirm(choices[index]))
            else dismiss()
        }
        override fun dismiss() = result.complete(p.dismiss())
    }
}

/** Holds the currently pending page prompt for Compose to render. */
class PromptState {
    var active by mutableStateOf<PromptRequest?>(null)
}

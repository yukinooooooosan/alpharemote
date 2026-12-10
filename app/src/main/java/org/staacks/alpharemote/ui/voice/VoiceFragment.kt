package org.staacks.alpharemote.ui.voice

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import org.staacks.alpharemote.R
import org.staacks.alpharemote.service.AlphaRemoteService
import org.staacks.alpharemote.ui.appearance.AppearanceViewModel
import org.staacks.alpharemote.ui.appearance.RuntimeSelfieTheme

class VoiceFragment : Fragment() {
    private var preview: VoicePreviewController? = null
    private var actorId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        actorId = savedInstanceState?.getString(ACTOR_KEY)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val controller = VoicePreviewController(requireContext(), lifecycleScope, AlphaRemoteService.selfieState,
            initialActorId = actorId)
        preview = controller
        val groups = VoiceLibrary.groups(requireContext())
        val appearance = ViewModelProvider(requireActivity())[AppearanceViewModel::class.java]
        return ComposeView(requireContext()).apply {
            id = R.id.voice_compose_view
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val state by controller.state.collectAsStateWithLifecycle()
                RuntimeSelfieTheme(appearance) {
                    VoiceScreen(state, groups, VoiceLibrary.actors, controller::selectActor, controller::play, controller::stop)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        preview?.setActive(true)
    }

    override fun onPause() {
        preview?.setActive(false)
        super.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString(ACTOR_KEY, preview?.state?.value?.actor?.id ?: actorId)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroyView() {
        actorId = preview?.state?.value?.actor?.id ?: actorId
        preview?.close()
        preview = null
        super.onDestroyView()
    }

    private companion object { const val ACTOR_KEY = "voice_actor" }
}

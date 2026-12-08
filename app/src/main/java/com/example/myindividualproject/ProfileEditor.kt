package com.example.myindividualproject

import android.app.Application
import android.app.Dialog
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.WindowManager
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.appcompat.app.AlertDialog
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.myindividualproject.databinding.DialogProfileEditorBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ProfileEditor : DialogFragment() {
    private val model by lazy { ViewModelProvider(this)[ProfileEditorModel::class.java] }
    private var binding: DialogProfileEditorBinding? = null
    private val photoPicker = registerForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) model.choosePhoto(uri)
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val args = requireArguments()
        val content = DialogProfileEditorBinding.inflate(LayoutInflater.from(requireContext()))
        binding = content
        model.open(args.getString(PROJECT).orEmpty(), args.getString(UID).orEmpty())
        content.name.setText(model.initialName)
        content.name.doAfterTextChanged { content.nameError.isVisible = false }
        content.choosePhoto.setOnClickListener { photoPicker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) }
        content.removePhoto.setOnClickListener { model.removePhoto() }

        model.state.observe(this) { state ->
            render(state)
            if (state.saved) {
                parentFragmentManager.setFragmentResult(TAG, Bundle.EMPTY)
                dismiss()
            }
        }
        return MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.edit_profile)
            .setView(content.root)
            .setPositiveButton(R.string.profile_save, null)
            .setNegativeButton(R.string.profile_cancel, null)
            .create()
    }

    override fun onStart() {
        super.onStart()
        val alert = requireDialog() as AlertDialog
        alert.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        alert.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val content = binding ?: return@setOnClickListener
            val name = content.name.text.toString().trim()
            if (name.isEmpty()) {
                content.name.requestFocus()
                content.nameError.isVisible = true
            } else {
                model.save(name)
            }
        }
        model.state.value?.let(::render)
    }

    override fun onDestroyView() {
        binding = null
        super.onDestroyView()
    }

    private fun render(state: ProfileEditorModel.State) {
        val content = binding ?: return
        content.avatar.showAvatar(state.photo)
        content.name.isEnabled = !state.busy
        content.choosePhoto.isEnabled = !state.busy
        content.removePhoto.isEnabled = !state.busy && state.photo != null
        content.message.isVisible = state.message != null
        state.message?.let { content.message.setText(it) }
        isCancelable = !state.busy
        (dialog as? AlertDialog)?.let {
            it.getButton(AlertDialog.BUTTON_POSITIVE)?.isEnabled = !state.busy
            it.getButton(AlertDialog.BUTTON_NEGATIVE)?.isEnabled = !state.busy
        }
    }

    companion object {
        internal const val TAG = "profile_editor"
        private const val PROJECT = "project"
        private const val UID = "uid"

        internal fun newInstance(account: Account) = ProfileEditor().apply {
            arguments = bundleOf(PROJECT to account.projectId, UID to account.uid)
        }
    }
}

internal class ProfileEditorModel(private val app: Application) : AndroidViewModel(app) {
    data class State(
        val photo: Bitmap? = null,
        val photoChanged: Boolean = false,
        val busy: Boolean = false,
        val saved: Boolean = false,
        val message: Int? = null
    )

    val state = MutableLiveData<State>()
    var initialName = ""
        private set
    private val auth = deviceAuth(app)
    private var owner: Account? = null

    fun open(project: String, uid: String) {
        if (state.value != null) return
        owner = auth.account?.takeIf { it.projectId == project && it.uid == uid }
        initialName = owner?.displayName.orEmpty()
        state.value = State(photo = owner?.let { readAvatar(app, it) })
    }

    fun choosePhoto(uri: Uri) {
        val draft = state.value ?: return
        if (draft.busy) return
        state.value = draft.copy(busy = true, message = null)
        viewModelScope.launch {
            val photo = withContext(Dispatchers.IO) { runCatching { decodeAvatar(app, uri) }.getOrNull() }
            state.value = if (photo == null) draft.copy(message = R.string.profile_photo_read_error)
            else draft.copy(photo = photo, photoChanged = true, message = null)
        }
    }

    fun removePhoto() {
        val draft = state.value ?: return
        if (!draft.busy) state.value = draft.copy(photo = null, photoChanged = true, message = null)
    }

    fun save(name: String) {
        val draft = state.value ?: return
        val account = auth.account
        if (draft.busy) return
        if (account == null || account.projectId != owner?.projectId || account.uid != owner?.uid) {
            state.value = draft.copy(message = R.string.profile_save_error)
            return
        }
        state.value = draft.copy(busy = true, message = null)
        if (account.displayName == name) {
            savePhoto(account, draft)
        } else {
            auth.updateDisplayName(account, name) { success ->
                if (success) savePhoto(account, draft)
                else state.value = draft.copy(message = R.string.profile_save_error)
            }
        }
    }

    private fun savePhoto(account: Account, draft: State) {
        viewModelScope.launch {
            val saved = !draft.photoChanged || withContext(Dispatchers.IO) {
                runCatching { writeAvatar(app, account, draft.photo) }.isSuccess
            }
            state.value = if (saved) draft.copy(saved = true, message = null)
            else draft.copy(message = R.string.profile_photo_save_error)
        }
    }
}

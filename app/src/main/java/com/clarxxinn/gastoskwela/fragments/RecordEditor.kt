package com.clarxxinn.gastoskwela.fragments

import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner

/** Resume the draft only after Room re-emits its record. Never reinsert a missing record. */
internal class RecordEditor : DefaultLifecycleObserver {
    private var draft: Bundle? = null
    private var dialog: AlertDialog? = null
    private var recordId = 0
    private var selectedDate: (() -> String)? = null

    val restoredDate: String? get() = draft?.getString("date")

    fun attach(owner: LifecycleOwner, state: Bundle?) {
        owner.lifecycle.addObserver(this)
        draft = state?.getBundle("editor")
    }

    fun show(form: AlertDialog, id: Int, date: () -> String) {
        dialog = form
        recordId = id
        selectedDate = date
        form.setOnDismissListener {
            if (dialog === form) {
                dialog = null
                selectedDate = null
            }
        }
        form.show()
        draft?.getBundle("fields")?.let { form.onRestoreInstanceState(it) }
    }

    fun save(state: Bundle) {
        val form = dialog
        if (form != null && form.isShowing && form.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled) {
            state.putBundle("editor", Bundle().apply {
                putInt("id", recordId)
                putString("date", selectedDate?.invoke())
                putBundle("fields", form.onSaveInstanceState())
            })
        } else if (draft != null) {
            state.putBundle("editor", draft)
        }
    }

    fun restore(open: (Int) -> Unit) {
        val saved = draft ?: return
        open(saved.getInt("id"))
        draft = null
    }

    override fun onDestroy(owner: LifecycleOwner) {
        dialog?.dismiss()
        dialog = null
        selectedDate = null
    }
}

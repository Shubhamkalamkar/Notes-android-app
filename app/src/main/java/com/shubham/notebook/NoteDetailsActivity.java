package com.shubham.notebook;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;

public class NoteDetailsActivity extends AppCompatActivity {

    EditText titleEditText, contentEditText;
    TextView saveNoteBtn, pageTitleTextView, noteMetaTextView;
    MaterialButton deleteButton;
    ImageView backBtn;
    ProgressBar saveProgressBar;

    String initialTitle = "", initialContent = "", docId, formattedTime = "";
    boolean isEditMode = false;
    boolean isRequestInProgress = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (utility.getCollectionReferenceForNotes() == null) {
            Intent intent = new Intent(this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            return;
        }

        setContentView(R.layout.activity_note_details);
        utility.applyHeaderAndBodyInsets(
                this,
                findViewById(R.id.root_layout),
                findViewById(R.id.header_layout),
                findViewById(R.id.body_container)
        );

        titleEditText = findViewById(R.id.notes_title_text);
        contentEditText = findViewById(R.id.notes_content_text);
        saveNoteBtn = findViewById(R.id.save_note_btn);
        pageTitleTextView = findViewById(R.id.page_title);
        noteMetaTextView = findViewById(R.id.note_meta_text_view);
        deleteButton = findViewById(R.id.delete_button);
        backBtn = findViewById(R.id.back_btn);
        saveProgressBar = findViewById(R.id.save_progress_bar);

        String passedTitle = getIntent().getStringExtra("title");
        String passedContent = getIntent().getStringExtra("content");
        docId = getIntent().getStringExtra("docId");
        String passedTime = getIntent().getStringExtra("formattedTime");

        initialTitle = passedTitle != null ? passedTitle : "";
        initialContent = passedContent != null ? passedContent : "";
        formattedTime = passedTime != null ? passedTime : "";

        if (docId != null && !docId.isEmpty()) {
            isEditMode = true;
        }

        titleEditText.setText(initialTitle);
        contentEditText.setText(initialContent);
        if (isEditMode) {
            pageTitleTextView.setText(R.string.edit_note);
            deleteButton.setVisibility(View.VISIBLE);
        }
        updateMetaText();

        contentEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateMetaText();
            }

            @Override
            public void afterTextChanged(Editable s) { }
        });

        backBtn.setOnClickListener(v -> handleBackAction());
        deleteButton.setOnClickListener(v -> confirmDeleteNote());
        saveNoteBtn.setOnClickListener(v -> saveNote());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                handleBackAction();
            }
        });
    }

    private void updateMetaText() {
        int chars = contentEditText.getText() != null ? contentEditText.getText().length() : 0;
        String charLabel = chars == 1 ? "1 character" : chars + " characters";
        if (isEditMode && !formattedTime.isEmpty()) {
            noteMetaTextView.setText(formattedTime + "  •  " + charLabel);
        } else {
            noteMetaTextView.setText(charLabel);
        }
    }

    private boolean hasUnsavedChanges() {
        String currentTitle = titleEditText.getText().toString().trim();
        String currentContent = contentEditText.getText().toString().trim();
        return !currentTitle.equals(initialTitle.trim())
                || !currentContent.equals(initialContent.trim());
    }

    private void handleBackAction() {
        if (isRequestInProgress) {
            return;
        }
        if (!hasUnsavedChanges()) {
            finish();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.discard_changes_title)
                .setMessage(R.string.discard_changes_message)
                .setPositiveButton(R.string.discard, (dialog, which) -> finish())
                .setNegativeButton(R.string.keep_editing, null)
                .show();
    }

    void saveNote() {
        if (isRequestInProgress) {
            return;
        }

        String noteTitle = titleEditText.getText().toString().trim();
        String noteContent = contentEditText.getText().toString().trim();

        if (!utility.isValidNoteTitle(noteTitle)) {
            titleEditText.setError("Title is required");
            return;
        }

        Note note = new Note();
        note.setTitle(noteTitle);
        note.setContent(noteContent);
        note.setTimestamp(Timestamp.now());

        saveNoteToFirebase(note);
    }

    void saveNoteToFirebase(Note note) {
        CollectionReference notesRef = utility.getCollectionReferenceForNotes();
        if (notesRef == null) {
            utility.showToast(this, "Session expired. Please login again.");
            finish();
            return;
        }

        DocumentReference documentReference = isEditMode
                ? notesRef.document(docId)
                : notesRef.document();

        Context appContext = getApplicationContext();
        if (!utility.isNetworkAvailable(this)) {
            documentReference.set(note).addOnFailureListener(e ->
                    utility.showToast(appContext,
                            utility.getErrorMessage(e, "Failed to sync note.")));
            utility.showToast(this, "Saved offline (will sync when online)");
            finish();
            return;
        }

        setInProgress(true);
        documentReference.set(note).addOnCompleteListener(this, task -> {
            setInProgress(false);
            if (task.isSuccessful()) {
                utility.showToast(NoteDetailsActivity.this, "Note saved");
                finish();
            } else {
                utility.showToast(NoteDetailsActivity.this,
                        utility.getErrorMessage(task.getException(), "Failed to save note"));
            }
        });
    }

    private void confirmDeleteNote() {
        if (isRequestInProgress || docId == null || docId.isEmpty()) {
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_note_confirm_title)
                .setMessage(R.string.delete_note_confirm_message)
                .setPositiveButton(R.string.delete, (dialog, which) -> deleteNote())
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    void deleteNote() {
        if (docId == null || docId.isEmpty()) {
            utility.showToast(this, "Cannot delete unsaved note");
            return;
        }

        CollectionReference notesRef = utility.getCollectionReferenceForNotes();
        if (notesRef == null) {
            utility.showToast(this, "Session expired. Please login again.");
            finish();
            return;
        }

        DocumentReference documentReference = notesRef.document(docId);
        Context appContext = getApplicationContext();
        if (!utility.isNetworkAvailable(this)) {
            documentReference.delete().addOnFailureListener(e ->
                    utility.showToast(appContext,
                            utility.getErrorMessage(e, "Failed to sync deletion.")));
            utility.showToast(this, "Deleted offline (will sync when online)");
            finish();
            return;
        }

        setInProgress(true);
        documentReference.delete().addOnCompleteListener(this, task -> {
            setInProgress(false);
            if (task.isSuccessful()) {
                utility.showToast(NoteDetailsActivity.this, "Note deleted");
                finish();
            } else {
                utility.showToast(NoteDetailsActivity.this,
                        utility.getErrorMessage(task.getException(), "Failed to delete note"));
            }
        });
    }

    private void setInProgress(boolean inProgress) {
        isRequestInProgress = inProgress;
        saveNoteBtn.setVisibility(inProgress ? View.INVISIBLE : View.VISIBLE);
        saveProgressBar.setVisibility(inProgress ? View.VISIBLE : View.GONE);
        saveNoteBtn.setEnabled(!inProgress);
        deleteButton.setEnabled(!inProgress);
        backBtn.setEnabled(!inProgress);
    }
}

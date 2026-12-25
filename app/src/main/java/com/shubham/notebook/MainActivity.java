package com.shubham.notebook;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    ExtendedFloatingActionButton addNoteBtn;
    RecyclerView recyclerView;
    ImageView menuBtn, clearSearchBtn;
    EditText searchEditText;
    TextView notesCountTextView, emptyNotesTextView;
    LinearLayout emptyNotesLayout;

    NoteAdapter noteAdapter;
    CollectionReference notesRef;
    ListenerRegistration notesListener;
    final List<NoteAdapter.NoteItem> allNotes = new ArrayList<>();
    String currentQuery = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        FirebaseAuth auth = FirebaseAuth.getInstance();
        FirebaseUser currentUser = auth.getCurrentUser();
        notesRef = utility.getCollectionReferenceForNotes();
        if (!utility.isUserAuthorized(currentUser) || notesRef == null) {
            if (currentUser != null) {
                auth.signOut();
            }
            navigateToLogin();
            return;
        }

        setContentView(R.layout.activity_main);
        utility.applyHeaderAndBodyInsets(
                this,
                findViewById(R.id.root_layout),
                findViewById(R.id.header_layout),
                findViewById(R.id.body_container)
        );

        addNoteBtn = findViewById(R.id.add_note_btn);
        recyclerView = findViewById(R.id.recycler_view);
        menuBtn = findViewById(R.id.menu_btn);
        clearSearchBtn = findViewById(R.id.clear_search_btn);
        searchEditText = findViewById(R.id.search_edit_text);
        notesCountTextView = findViewById(R.id.notes_count_text_view);
        emptyNotesTextView = findViewById(R.id.empty_notes_text_view);
        emptyNotesLayout = findViewById(R.id.empty_notes_layout);

        addNoteBtn.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, NoteDetailsActivity.class)));
        menuBtn.setOnClickListener(v -> showMenu());

        setupRecyclerView();
        setupSearch();
    }

    private void setupRecyclerView() {
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        noteAdapter = new NoteAdapter(this);
        recyclerView.setAdapter(noteAdapter);

        recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                if (dy > 10 && addNoteBtn.isExtended()) {
                    addNoteBtn.shrink();
                } else if (dy < -10 && !addNoteBtn.isExtended()) {
                    addNoteBtn.extend();
                }
            }
        });
    }

    private void setupSearch() {
        searchEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentQuery = s != null ? s.toString() : "";
                clearSearchBtn.setVisibility(currentQuery.trim().isEmpty() ? View.GONE : View.VISIBLE);
                applySearchFilter();
            }

            @Override
            public void afterTextChanged(Editable s) { }
        });

        clearSearchBtn.setOnClickListener(v -> searchEditText.setText(""));
    }

    private void startListeningNotes() {
        if (notesRef == null || notesListener != null) {
            return;
        }
        notesListener = notesRef.orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) {
                        utility.showToast(MainActivity.this,
                                utility.getErrorMessage(error, "Failed to load notes."));
                        return;
                    }
                    allNotes.clear();
                    if (snapshots != null) {
                        for (DocumentSnapshot doc : snapshots.getDocuments()) {
                            Note note = doc.toObject(Note.class);
                            if (note == null) {
                                continue;
                            }
                            String title = note.getTitle() != null ? note.getTitle() : "";
                            String content = note.getContent() != null ? note.getContent() : "";
                            Timestamp ts = note.getTimestamp();
                            long millis = ts != null ? ts.toDate().getTime() : 0L;
                            String formatted = utility.timestampToString(ts);
                            allNotes.add(new NoteAdapter.NoteItem(doc.getId(), title, content, formatted, millis));
                        }
                    }
                    applySearchFilter();
                });
    }

    private void applySearchFilter() {
        List<NoteAdapter.NoteItem> filtered = new ArrayList<>();
        for (NoteAdapter.NoteItem item : allNotes) {
            if (utility.matchesNoteQuery(item.title, item.content, currentQuery)) {
                filtered.add(item);
            }
        }
        noteAdapter.submitList(filtered);

        int totalCount = allNotes.size();
        notesCountTextView.setText(totalCount == 1 ? "1 note" : totalCount + " notes");

        if (filtered.isEmpty()) {
            emptyNotesLayout.setVisibility(View.VISIBLE);
            boolean hasQuery = !currentQuery.trim().isEmpty();
            emptyNotesTextView.setText(hasQuery ? R.string.no_search_results : R.string.empty_notes_message);
        } else {
            emptyNotesLayout.setVisibility(View.GONE);
        }
    }

    void showMenu() {
        PopupMenu popupMenu = new PopupMenu(MainActivity.this, menuBtn);
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null && user.getEmail() != null && !user.getEmail().isEmpty()) {
            MenuItem emailItem = popupMenu.getMenu().add(user.getEmail());
            emailItem.setEnabled(false);
        }
        popupMenu.getMenu().add(R.string.logout);
        popupMenu.setOnMenuItemClickListener(menuItem -> {
            if (getString(R.string.logout).contentEquals(menuItem.getTitle())) {
                logoutUser();
                return true;
            }
            return false;
        });
        popupMenu.show();
    }

    private void logoutUser() {
        FirebaseAuth.getInstance().signOut();
        utility.getGoogleSignInClient(this)
                .signOut()
                .addOnCompleteListener(this, task -> navigateToLogin());
    }

    private void navigateToLogin() {
        Intent intent = new Intent(MainActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onStart() {
        super.onStart();
        startListeningNotes();
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (notesListener != null) {
            notesListener.remove();
            notesListener = null;
        }
    }
}

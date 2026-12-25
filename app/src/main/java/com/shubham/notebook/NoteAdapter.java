package com.shubham.notebook;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.util.Objects;

public class NoteAdapter extends ListAdapter<NoteAdapter.NoteItem, NoteAdapter.NoteViewHolder> {

    public static class NoteItem {
        public final String docId;
        public final String title;
        public final String content;
        public final String formattedTime;
        public final long timestampMillis;

        public NoteItem(@NonNull String docId,
                        @NonNull String title,
                        @NonNull String content,
                        @NonNull String formattedTime,
                        long timestampMillis) {
            this.docId = docId;
            this.title = title;
            this.content = content;
            this.formattedTime = formattedTime;
            this.timestampMillis = timestampMillis;
        }
    }

    private static final DiffUtil.ItemCallback<NoteItem> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<NoteItem>() {
                @Override
                public boolean areItemsTheSame(@NonNull NoteItem oldItem, @NonNull NoteItem newItem) {
                    return oldItem.docId.equals(newItem.docId);
                }

                @Override
                public boolean areContentsTheSame(@NonNull NoteItem oldItem, @NonNull NoteItem newItem) {
                    return oldItem.timestampMillis == newItem.timestampMillis
                            && Objects.equals(oldItem.title, newItem.title)
                            && Objects.equals(oldItem.content, newItem.content)
                            && Objects.equals(oldItem.formattedTime, newItem.formattedTime);
                }
            };

    private final Context context;

    public NoteAdapter(@NonNull Context context) {
        super(DIFF_CALLBACK);
        this.context = context;
    }

    @Override
    public void onBindViewHolder(@NonNull NoteViewHolder holder, int position) {
        NoteItem note = getItem(position);
        holder.titleTextView.setText(note.title);
        holder.contentTextView.setText(note.content);
        holder.contentTextView.setVisibility(note.content.isEmpty() ? View.GONE : View.VISIBLE);
        holder.timestampTextView.setText(note.formattedTime);

        holder.itemView.setOnClickListener(v -> {
            int adapterPos = holder.getAdapterPosition();
            if (adapterPos == RecyclerView.NO_POSITION || adapterPos >= getItemCount()) {
                return;
            }
            NoteItem clickedNote = getItem(adapterPos);
            Intent intent = new Intent(context, NoteDetailsActivity.class);
            intent.putExtra("title", clickedNote.title);
            intent.putExtra("content", clickedNote.content);
            intent.putExtra("docId", clickedNote.docId);
            intent.putExtra("formattedTime", clickedNote.formattedTime);
            context.startActivity(intent);
        });
    }

    @NonNull
    @Override
    public NoteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.recycler_note_item, parent, false);
        return new NoteViewHolder(view);
    }

    static class NoteViewHolder extends RecyclerView.ViewHolder {

        final TextView titleTextView, contentTextView, timestampTextView;

        NoteViewHolder(@NonNull View itemView) {
            super(itemView);
            titleTextView = itemView.findViewById(R.id.note_title_text_view);
            contentTextView = itemView.findViewById(R.id.note_content_text_view);
            timestampTextView = itemView.findViewById(R.id.note_timestamp_text_view);
        }
    }
}

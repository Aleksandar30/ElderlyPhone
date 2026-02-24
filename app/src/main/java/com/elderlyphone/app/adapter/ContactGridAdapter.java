package com.elderlyphone.app.adapter;

import android.content.Context;
import android.util.DisplayMetrics;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.elderlyphone.app.R;
import com.elderlyphone.app.model.Contact;

import java.util.List;

/**
 * Displays contacts as a 2-column grid where each cell occupies half the screen height,
 * so exactly 4 contacts (2 × 2) are visible at once. The user scrolls down to see more.
 */
public class ContactGridAdapter extends RecyclerView.Adapter<ContactGridAdapter.ViewHolder> {

    public interface OnContactClickListener {
        void onContactClicked(Contact contact);
    }

    private final Context context;
    private List<Contact> contacts;
    private final OnContactClickListener listener;

    public ContactGridAdapter(Context context, List<Contact> contacts,
                               OnContactClickListener listener) {
        this.context   = context;
        this.contacts  = contacts;
        this.listener  = listener;
    }

    public void setContacts(List<Contact> contacts) {
        this.contacts = contacts;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_contact, parent, false);

        // Each cell = half the screen height so exactly 2 rows fit on screen
        DisplayMetrics dm = context.getResources().getDisplayMetrics();
        int cellHeight = dm.heightPixels / 2;

        RecyclerView.LayoutParams lp = (RecyclerView.LayoutParams) view.getLayoutParams();
        if (lp == null) lp = new RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, cellHeight);
        else lp.height = cellHeight;
        view.setLayoutParams(lp);

        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Contact contact = contacts.get(position);
        holder.nameText.setText(contact.getName());

        if (contact.getPhotoUri() != null) {
            Glide.with(context)
                    .load(contact.getPhotoUri())
                    .placeholder(R.drawable.ic_person_placeholder)
                    .error(R.drawable.ic_person_placeholder)
                    .centerCrop()
                    .into(holder.photoImage);
        } else {
            holder.photoImage.setImageResource(R.drawable.ic_person_placeholder);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onContactClicked(contact);
        });
    }

    @Override
    public int getItemCount() {
        return contacts.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView photoImage;
        final TextView  nameText;

        ViewHolder(View v) {
            super(v);
            photoImage = v.findViewById(R.id.contact_photo);
            nameText   = v.findViewById(R.id.contact_name);
        }
    }
}

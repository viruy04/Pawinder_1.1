package com.example.pawinder_11.ui.feed;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.example.pawinder_11.R;
import com.example.pawinder_11.logic.feed.FeedLogicProvider;
import com.example.pawinder_11.model.Pet;
import com.example.pawinder_11.utils.PetAge;
import com.example.pawinder_11.utils.TranslationManager;
import java.util.List;

public class FeedAdapter extends RecyclerView.Adapter<FeedAdapter.FeedViewHolder> {

    private final Context context;
    private final List<Pet> petList;
    private final ColorDrawable darkPlaceholder = new ColorDrawable(Color.parseColor("#1C1C1E"));

    public FeedAdapter(Context context, List<Pet> petList) {
        this.context = context;
        this.petList = petList;
    }

    @NonNull
    @Override
    public FeedViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_feed_pet, parent, false);
        return new FeedViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull FeedViewHolder holder, int position) {
        Pet pet = petList.get(position);
        String petName = pet.getName() == null ? "" : pet.getName();
        holder.tvAge.setText(PetAge.format(context, pet.getBirthday()));
        holder.tvAge.setVisibility(
                pet.getBirthday() == null || pet.getBirthday().trim().isEmpty()
                        ? View.GONE
                        : View.VISIBLE);
        String description = pet.getDescription();
        bindTranslated(holder.tvDescription, description);
        holder.tvDescription.setVisibility(
                description == null || description.trim().isEmpty() ? View.GONE : View.VISIBLE);

        // Карточки ленты не открывают подробную анкету по нажатию.
        holder.itemView.setOnClickListener(null);

        bindTranslated(holder.tvName, petName);
        holder.progressBarItem.setVisibility(View.GONE);
        holder.tvName.setVisibility(View.VISIBLE);
        holder.ivPhoto.setVisibility(View.VISIBLE);
        holder.ivPhotoBg.setVisibility(View.VISIBLE);

        String photoUrl =
                FeedLogicProvider.getInstance()
                        .resolvePhotoUrl(
                                pet.getPhotoUrl(), "https://pawinder-server.onrender.com/");
        if (photoUrl != null) {
            Glide.with(context)
                    .load(photoUrl)
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .centerCrop()
                    .placeholder(darkPlaceholder)
                    .error(darkPlaceholder)
                    .into(holder.ivPhotoBg);

            Glide.with(context)
                    .load(photoUrl)
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .fitCenter()
                    .placeholder(darkPlaceholder)
                    .error(darkPlaceholder)
                    .into(holder.ivPhoto);
        } else {
            holder.ivPhotoBg.setImageDrawable(darkPlaceholder);
            holder.ivPhoto.setImageDrawable(darkPlaceholder);
        }
    }

    private void bindTranslated(TextView target, String input) {
        String original = input == null ? "" : input;
        Object token = new Object();
        target.setTag(token);
        target.setText(TranslationManager.initialText(context, original));
        if (original.isEmpty()) return;
        TranslationManager.translateForDisplay(
                context,
                original,
                new TranslationManager.TranslationCallback() {
                    @Override
                    public void onSuccess(String translated) {
                        if (token == target.getTag()) target.setText(translated);
                    }

                    @Override
                    public void onError(Throwable error) {
                        if (token == target.getTag()) target.setText(original);
                    }
                });
    }

    @Override
    public int getItemCount() {
        return petList.size();
    }

    static class FeedViewHolder extends RecyclerView.ViewHolder {
        ImageView ivPhoto;
        ImageView ivPhotoBg;
        TextView tvName;
        TextView tvAge;
        TextView tvDescription;
        ProgressBar progressBarItem; // Объявляем ProgressBar

        public FeedViewHolder(@NonNull View itemView) {
            super(itemView);
            ivPhoto = itemView.findViewById(R.id.ivFeedPhoto);
            ivPhotoBg = itemView.findViewById(R.id.ivFeedPhotoBg);
            tvAge = itemView.findViewById(R.id.tvFeedAge);
            tvDescription = itemView.findViewById(R.id.tvFeedDescription);
            tvName = itemView.findViewById(R.id.tvFeedName);
            progressBarItem = itemView.findViewById(R.id.progressBarItem); // Инициализируем
        }
    }
}

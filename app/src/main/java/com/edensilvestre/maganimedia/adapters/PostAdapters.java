package com.edensilvestre.maganimedia.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.edensilvestre.maganimedia.R;
import com.edensilvestre.maganimedia.rss.Comment;
import com.edensilvestre.maganimedia.rss.Post;

import java.util.List;

public class PostAdapters {

    public interface OnPostClickListener {
        void onPostClick(Post post);
    }

    public interface OnPostShareListener {
        void onPostShare(Post post);
    }

    private static void bindImage(ImageView imageView, Post post) {
        if (post.hasImage()) {
            Glide.with(imageView.getContext())
                    .load(post.getImageUrl())
                    .placeholder(R.drawable.splash_icon)
                    .error(R.drawable.splash_icon)
                    .centerCrop()
                    .into(imageView);
        } else {
            imageView.setImageResource(R.drawable.splash_icon);
            imageView.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            int pad = (int) (16 * imageView.getResources().getDisplayMetrics().density);
            imageView.setPadding(pad, pad, pad, pad);
            return;
        }
        imageView.setPadding(0, 0, 0, 0);
        imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
    }

    private static String buildMeta(Context context, Post post) {
        String comments;
        if (post.getCommentCount() == 0) {
            comments = context.getString(R.string.no_comments_count);
        } else if (post.getCommentCount() == 1) {
            comments = context.getString(R.string.one_comment);
        } else {
            comments = context.getString(R.string.comments_count_format, post.getCommentCount());
        }
        if (post.getPublishedFormatted().isEmpty()) {
            return comments;
        }
        return post.getPublishedFormatted() + "  |  " + comments;
    }

    // 1. Hero Slider Adapter
    public static class HeroPagerAdapter extends RecyclerView.Adapter<HeroPagerAdapter.VH> {
        private final List<Post> items;
        private final OnPostClickListener listener;

        public HeroPagerAdapter(List<Post> items, OnPostClickListener listener) {
            this.items = items;
            this.listener = listener;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_hero_slide, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            Post post = items.get(position);
            h.title.setText(post.getTitle());
            h.summary.setText(post.getSummary());
            bindImage(h.image, post);
            View.OnClickListener click = v -> listener.onPostClick(post);
            h.itemView.setOnClickListener(click);
            h.cta.setOnClickListener(click);
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static class VH extends RecyclerView.ViewHolder {
            final TextView title, summary, cta;
            final ImageView image;

            VH(@NonNull View itemView) {
                super(itemView);
                title = itemView.findViewById(R.id.hero_title);
                summary = itemView.findViewById(R.id.hero_summary);
                cta = itemView.findViewById(R.id.hero_cta);
                image = itemView.findViewById(R.id.hero_image);
            }
        }
    }

    // 2. 3-Column Strip Adapter (with share overlay)
    public static class StripAdapter extends RecyclerView.Adapter<StripAdapter.VH> {
        private final List<Post> items;
        private final OnPostClickListener clickListener;
        private final OnPostShareListener shareListener;

        public StripAdapter(List<Post> items, OnPostClickListener clickListener, OnPostShareListener shareListener) {
            this.items = items;
            this.clickListener = clickListener;
            this.shareListener = shareListener;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_strip_card, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            Post post = items.get(position);
            h.title.setText(post.getTitle());
            bindImage(h.image, post);
            int[] overlays = {0x999C27B0, 0x997B1FA2, 0x88333333};
            h.overlay.setBackgroundColor(overlays[position % overlays.length]);
            h.itemView.setOnClickListener(v -> clickListener.onPostClick(post));
            h.open.setOnClickListener(v -> clickListener.onPostClick(post));
            h.share.setOnClickListener(v -> shareListener.onPostShare(post));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static class VH extends RecyclerView.ViewHolder {
            final ImageView image;
            final View overlay;
            final ImageButton share, open;
            final TextView title;

            VH(@NonNull View itemView) {
                super(itemView);
                image = itemView.findViewById(R.id.strip_image);
                overlay = itemView.findViewById(R.id.strip_overlay);
                share = itemView.findViewById(R.id.strip_share);
                open = itemView.findViewById(R.id.strip_open);
                title = itemView.findViewById(R.id.strip_title);
            }
        }
    }

    // 3. Favorite Anime & Manga Poster Row Adapter
    public static class FavoritesAdapter extends RecyclerView.Adapter<FavoritesAdapter.VH> {
        private final List<Post> items;
        private final OnPostClickListener listener;

        public FavoritesAdapter(List<Post> items, OnPostClickListener listener) {
            this.items = items;
            this.listener = listener;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_favorite_card, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            Post post = items.get(position);
            h.label.setText(post.getTitle());
            bindImage(h.image, post);
            h.itemView.setOnClickListener(v -> listener.onPostClick(post));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static class VH extends RecyclerView.ViewHolder {
            final ImageView image;
            final TextView label;

            VH(@NonNull View itemView) {
                super(itemView);
                image = itemView.findViewById(R.id.fav_image);
                label = itemView.findViewById(R.id.fav_label);
            }
        }
    }

    // 4. Featured Wide 16:9 Card Adapter
    public static class FeaturedAdapter extends RecyclerView.Adapter<FeaturedAdapter.VH> {
        private final List<Post> items;
        private final OnPostClickListener listener;

        public FeaturedAdapter(List<Post> items, OnPostClickListener listener) {
            this.items = items;
            this.listener = listener;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_featured_card, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            Post post = items.get(position);
            h.title.setText(post.getTitle());
            h.meta.setText(buildMeta(h.itemView.getContext(), post));
            h.summary.setText(post.getSummary());
            String primaryCat = post.getPrimaryCategory();
            if (primaryCat.isEmpty()) {
                h.badge.setVisibility(View.GONE);
            } else {
                h.badge.setVisibility(View.VISIBLE);
                h.badge.setText(primaryCat);
            }
            bindImage(h.image, post);
            h.itemView.setOnClickListener(v -> listener.onPostClick(post));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static class VH extends RecyclerView.ViewHolder {
            final ImageView image;
            final TextView badge, title, meta, summary;

            VH(@NonNull View itemView) {
                super(itemView);
                image = itemView.findViewById(R.id.featured_image);
                badge = itemView.findViewById(R.id.featured_badge);
                title = itemView.findViewById(R.id.featured_title);
                meta = itemView.findViewById(R.id.featured_meta);
                summary = itemView.findViewById(R.id.featured_summary);
            }
        }
    }

    // 5. Latest Posts Horizontal Row Adapter (image left + gray box right)
    public static class LatestAdapter extends RecyclerView.Adapter<LatestAdapter.VH> {
        private final List<Post> items;
        private final OnPostClickListener listener;

        public LatestAdapter(List<Post> items, OnPostClickListener listener) {
            this.items = items;
            this.listener = listener;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_latest_row, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            Post post = items.get(position);
            h.title.setText(post.getTitle());
            h.meta.setText(buildMeta(h.itemView.getContext(), post));
            h.summary.setText(post.getSummary());
            bindImage(h.image, post);
            h.itemView.setOnClickListener(v -> listener.onPostClick(post));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static class VH extends RecyclerView.ViewHolder {
            final ImageView image;
            final TextView title, meta, summary;

            VH(@NonNull View itemView) {
                super(itemView);
                image = itemView.findViewById(R.id.latest_image);
                title = itemView.findViewById(R.id.latest_title);
                meta = itemView.findViewById(R.id.latest_meta);
                summary = itemView.findViewById(R.id.latest_summary);
            }
        }
    }

    // 6. Related Posts Adapter (horizontal tag-matched cards on single post)
    public static class RelatedAdapter extends RecyclerView.Adapter<RelatedAdapter.VH> {
        private final List<Post> items;
        private final OnPostClickListener listener;

        public RelatedAdapter(List<Post> items, OnPostClickListener listener) {
            this.items = items;
            this.listener = listener;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_related_card, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            Post post = items.get(position);
            h.title.setText(post.getTitle());
            h.date.setText(post.getPublishedFormatted());
            String tag = post.getPrimaryCategory();
            if (tag.isEmpty()) {
                h.tag.setVisibility(View.GONE);
            } else {
                h.tag.setVisibility(View.VISIBLE);
                h.tag.setText(tag);
            }
            bindImage(h.image, post);
            h.itemView.setOnClickListener(v -> listener.onPostClick(post));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static class VH extends RecyclerView.ViewHolder {
            final ImageView image;
            final TextView tag, title, date;

            VH(@NonNull View itemView) {
                super(itemView);
                image = itemView.findViewById(R.id.related_image);
                tag = itemView.findViewById(R.id.related_tag);
                title = itemView.findViewById(R.id.related_title);
                date = itemView.findViewById(R.id.related_date);
            }
        }
    }

    // 7. Recent Comments Adapter
    public static class CommentsAdapter extends RecyclerView.Adapter<CommentsAdapter.VH> {
        private final List<Comment> items;

        public CommentsAdapter(List<Comment> items) {
            this.items = items;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_comment, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            Comment c = items.get(position);
            h.author.setText(c.getAuthor());
            h.body.setText(c.getContent());
            h.date.setText(c.getPublishedFormatted());
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static class VH extends RecyclerView.ViewHolder {
            final TextView author, body, date;

            VH(@NonNull View itemView) {
                super(itemView);
                author = itemView.findViewById(R.id.comment_author);
                body = itemView.findViewById(R.id.comment_body);
                date = itemView.findViewById(R.id.comment_date);
            }
        }
    }
}

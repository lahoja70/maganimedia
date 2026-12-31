package com.edensilvestre.maganimedia.fragments;

import android.annotation.SuppressLint;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.edensilvestre.maganimedia.R;
import com.edensilvestre.maganimedia.activity.MainActivity;
import com.edensilvestre.maganimedia.adapters.PostAdapters;
import com.edensilvestre.maganimedia.rss.BloggerRssRepository;
import com.edensilvestre.maganimedia.rss.Post;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class PostDetailFragment extends Fragment {

    private static final String ARG_POST = "arg_post";
    private Post post;
    private WebView detailWebView;

    public PostDetailFragment() {
    }

    public static PostDetailFragment newInstance(Post post) {
        PostDetailFragment fragment = new PostDetailFragment();
        Bundle args = new Bundle();
        args.putSerializable(ARG_POST, post);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            post = (Post) getArguments().getSerializable(ARG_POST);
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_post_detail, container, false);
        if (post == null) {
            return view;
        }

        TextView btnBack = view.findViewById(R.id.btn_detail_back);
        TextView title = view.findViewById(R.id.detail_title);
        TextView meta = view.findViewById(R.id.detail_meta);
        MaterialCardView heroCard = view.findViewById(R.id.detail_image_card);
        ImageView hero = view.findViewById(R.id.detail_image);
        ChipGroup chips = view.findViewById(R.id.detail_chips);
        ImageButton btnShare = view.findViewById(R.id.btn_detail_share);
        ImageButton btnCopy = view.findViewById(R.id.btn_detail_copy);
        View btnTranslate = view.findViewById(R.id.btn_detail_translate);
        View btnOpenWeb = view.findViewById(R.id.btn_detail_open_web);
        detailWebView = view.findViewById(R.id.detail_webview);
        LinearLayout relatedSection = view.findViewById(R.id.related_section);
        RecyclerView rvRelated = view.findViewById(R.id.rv_detail_related);
        LinearLayout categoriesList = view.findViewById(R.id.detail_categories_list);
        RecyclerView rvPopular = view.findViewById(R.id.rv_detail_popular);

        btnBack.setOnClickListener(v -> {
            if (getActivity() != null) {
                requireActivity().getSupportFragmentManager().popBackStack();
            }
        });

        title.setText(post.getTitle());
        meta.setText(buildMetaText());

        if (post.hasImage()) {
            heroCard.setVisibility(View.VISIBLE);
            Glide.with(this)
                    .load(post.getImageUrl())
                    .placeholder(R.drawable.splash_icon)
                    .error(R.drawable.splash_icon)
                    .centerCrop()
                    .into(hero);
        } else {
            heroCard.setVisibility(View.GONE);
        }

        // Clickable tag chips -> filters feed by tag
        for (String cat : post.getCategories()) {
            if (cat.equalsIgnoreCase("Maganimedia")) continue;
            Chip chip = new Chip(requireContext());
            chip.setText(cat);
            chip.setChipBackgroundColorResource(R.color.colorPrimaryLight);
            chip.setTextColor(ContextCompat.getColor(requireContext(), R.color.colorPrimaryDark));
            chip.setOnClickListener(v -> openCategory(cat));
            chips.addView(chip);
        }

        btnShare.setOnClickListener(v -> sharePost());
        btnCopy.setOnClickListener(v -> copyLink());
        btnTranslate.setOnClickListener(v -> openTranslated());
        btnOpenWeb.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity && !post.getLink().isEmpty()) {
                ((MainActivity) getActivity()).openWebFallback(post.getLink() + "?m=0");
            }
        });

        // Styled hybrid body preserving Blogger inline colors & responsive embeds
        setupDetailWebView(detailWebView, post.getContentHtml());

        // Related Posts by Blogger tags (RSS feed with Atom fallback)
        rvRelated.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        BloggerRssRepository.fetchRelatedPosts(post, 6, new BloggerRssRepository.Callback<List<Post>>() {
            @Override
            public void onSuccess(List<Post> relatedPosts) {
                if (!isAdded()) return;
                if (relatedPosts.isEmpty()) {
                    relatedSection.setVisibility(View.GONE);
                } else {
                    relatedSection.setVisibility(View.VISIBLE);
                    rvRelated.setAdapter(new PostAdapters.RelatedAdapter(relatedPosts, nextPost ->
                            requireActivity().getSupportFragmentManager()
                                    .beginTransaction()
                                    .replace(R.id.fragment_container, PostDetailFragment.newInstance(nextPost))
                                    .addToBackStack("post_detail")
                                    .commit()));
                }
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                relatedSection.setVisibility(View.GONE);
            }
        });

        // Categories with counts & Popular entries below the article
        List<Post> cached = BloggerRssRepository.getCachedAllPosts();
        populateCategories(categoriesList, BloggerRssRepository.computeCategoryCounts(cached));
        rvPopular.setLayoutManager(new LinearLayoutManager(getContext()));
        if (cached != null) {
            List<Post> popular = new ArrayList<>();
            for (Post p : cached) {
                if (!p.getId().equals(post.getId()) && popular.size() < 4) {
                    popular.add(p);
                }
            }
            rvPopular.setAdapter(new PostAdapters.LatestAdapter(popular, nextPost ->
                    requireActivity().getSupportFragmentManager()
                            .beginTransaction()
                            .replace(R.id.fragment_container, PostDetailFragment.newInstance(nextPost))
                            .addToBackStack("post_detail")
                            .commit()));
        }

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (getActivity() instanceof MainActivity) {
            ActionBar bar = ((MainActivity) getActivity()).getSupportActionBar();
            if (bar != null) {
                bar.setTitle(getString(R.string.app_name));
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void setupDetailWebView(WebView webView, String contentHtml) {
        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        s.setDefaultTextEncodingName("utf-8");

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return handleExternalLink(request.getUrl().toString());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return handleExternalLink(url);
            }
        });

        String safeBody = contentHtml != null ? contentHtml : "";
        String styledHtml = "<!DOCTYPE html><html><head>"
                + "<meta name='viewport' content='width=device-width, initial-scale=1.0'>"
                + "<style>"
                + "body{font-family:sans-serif;font-size:15.5px;line-height:1.65;color:#2c3e50;margin:0;padding:0;background:#ffffff;word-wrap:break-word;}"
                + "img{max-width:100%!important;height:auto!important;border-radius:8px;margin:10px 0;display:block;}"
                + "iframe,embed,video{max-width:100%!important;border:0;border-radius:8px;}"
                + "a{color:#C2185B;text-decoration:none;font-weight:bold;}"
                + "h1,h2,h3{color:#1f1f1f;line-height:1.3;}"
                + "</style></head><body>"
                + safeBody
                + "</body></html>";

        webView.loadDataWithBaseURL("https://maganimedia.blogspot.com", styledHtml, "text/html", "UTF-8", null);
    }

    private boolean handleExternalLink(String url) {
        if (url == null) return false;
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(intent);
        } catch (Exception ignored) {
        }
        return true;
    }

    private void populateCategories(LinearLayout container, Map<String, Integer> counts) {
        container.removeAllViews();
        if (counts.isEmpty()) return;

        int dividerColor = ContextCompat.getColor(requireContext(), R.color.divider_gray);
        int textColor = ContextCompat.getColor(requireContext(), R.color.text_dark);

        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            TextView tv = new TextView(requireContext());
            tv.setText("+ " + entry.getKey() + " (" + entry.getValue() + ")");
            tv.setTextColor(textColor);
            tv.setTextSize(14.5f);
            int padV = (int) (11 * getResources().getDisplayMetrics().density);
            tv.setPadding(0, padV, 0, padV);
            tv.setBackgroundResource(android.R.drawable.list_selector_background);
            tv.setOnClickListener(v -> openCategory(entry.getKey()));
            container.addView(tv);

            View divider = new View(requireContext());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 1);
            divider.setBackgroundColor(dividerColor);
            container.addView(divider, lp);
        }
    }

    private void openCategory(String label) {
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, FeedFragment.newInstance(label))
                .addToBackStack("category_" + label)
                .commit();
    }

    private void sharePost() {
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_SUBJECT, post.getTitle());
        intent.putExtra(Intent.EXTRA_TEXT, post.getTitle() + "\n\n" + post.getLink());
        startActivity(Intent.createChooser(intent, getString(R.string.btn_share)));
    }

    private void copyLink() {
        ClipboardManager clipboard = (ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null && !post.getLink().isEmpty()) {
            clipboard.setPrimaryClip(ClipData.newPlainText(post.getTitle(), post.getLink()));
            Toast.makeText(getContext(), R.string.link_copied, Toast.LENGTH_SHORT).show();
        }
    }

    private void openTranslated() {
        if (post.getLink().isEmpty() || !(getActivity() instanceof MainActivity)) return;
        String url = post.getLink();
        String translated = url.replace("https://maganimedia.blogspot.com", "https://maganimedia-blogspot-com.translate.goog")
                + (url.contains("?") ? "&" : "?") + "_x_tr_sl=es&_x_tr_tl=en&_x_tr_hl=en";
        ((MainActivity) getActivity()).openWebFallback(translated);
    }

    private String buildMetaText() {
        String comments;
        if (post.getCommentCount() == 0) {
            comments = getString(R.string.no_comments_count);
        } else if (post.getCommentCount() == 1) {
            comments = getString(R.string.one_comment);
        } else {
            comments = getString(R.string.comments_count_format, post.getCommentCount());
        }
        String author = post.getAuthor().isEmpty() ? "" : "  •  " + post.getAuthor();
        return post.getPublishedFormatted() + "  |  " + comments + author;
    }

    @Override
    public void onDestroyView() {
        if (detailWebView != null) {
            detailWebView.destroy();
            detailWebView = null;
        }
        super.onDestroyView();
    }
}

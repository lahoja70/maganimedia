package com.edensilvestre.maganimedia.fragments;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.core.content.ContextCompat;
import androidx.core.view.MenuHost;
import androidx.core.view.MenuProvider;
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.lifecycle.Lifecycle;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import androidx.viewpager2.widget.ViewPager2;

import com.edensilvestre.maganimedia.R;
import com.edensilvestre.maganimedia.activity.MainActivity;
import com.edensilvestre.maganimedia.adapters.PostAdapters;
import com.edensilvestre.maganimedia.rss.BloggerRssRepository;
import com.edensilvestre.maganimedia.rss.Comment;
import com.edensilvestre.maganimedia.rss.Post;
import com.edensilvestre.maganimedia.utils.AdsManager;
import com.edensilvestre.maganimedia.utils.Config;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class FeedFragment extends Fragment implements MenuProvider {

    private static final String ARG_LABEL = "arg_label";
    private static final String ARG_QUERY = "arg_query";
    private static final int PAGE_SIZE = 10;

    private String currentLabel = "";
    private String currentQuery = "";
    private int currentPage = 1;

    private SwipeRefreshLayout swipeRefresh;
    private NestedScrollView feedScroll;
    private LinearLayout homeSectionsContainer, filterHeader, searchBarContainer, heroDots;
    private TextView filterTitle, filterSubtitle, latestSectionTitle, latestSectionSub;
    private TextView txtEmpty, txtNoComments, txtFeedError, txtPageNumber, btnPrevPage, btnNextPage;
    private TextView tabHome, tabAnime, tabManga, tabMovies;
    private EditText editSearch;
    private ProgressBar progressBar;
    private LinearLayout errorContainer;
    private ViewPager2 heroPager;
    private RecyclerView rvStrip, rvFavorites, rvFeatured, rvLatest, rvComments;

    private final List<Post> allLatestPosts = new ArrayList<>();
    private ViewPager2.OnPageChangeCallback heroPageCallback;

    public FeedFragment() {
    }

    public static FeedFragment newInstance(String label) {
        return newInstance(label, "");
    }

    public static FeedFragment newInstance(String label, String searchQuery) {
        FeedFragment fragment = new FeedFragment();
        Bundle args = new Bundle();
        args.putString(ARG_LABEL, label != null ? label : "");
        args.putString(ARG_QUERY, searchQuery != null ? searchQuery : "");
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            currentLabel = getArguments().getString(ARG_LABEL, "");
            currentQuery = getArguments().getString(ARG_QUERY, "");
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_feed, container, false);

        bindViews(view);
        setupListeners(view);
        updateActiveTabColors();
        loadFeed(true);
        loadComments();

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        ActionBar actionBar = getActionBar();
        if (actionBar != null) {
            actionBar.setTitle(getString(R.string.app_name));
        }
        MenuHost menuHost = requireActivity();
        menuHost.addMenuProvider(this, getViewLifecycleOwner(), Lifecycle.State.RESUMED);
    }

    private void bindViews(View v) {
        swipeRefresh = v.findViewById(R.id.swipe_refresh);
        feedScroll = v.findViewById(R.id.feed_scroll);
        homeSectionsContainer = v.findViewById(R.id.home_sections_container);
        filterHeader = v.findViewById(R.id.filter_header);
        searchBarContainer = v.findViewById(R.id.search_bar_container);
        heroDots = v.findViewById(R.id.hero_dots);

        filterTitle = v.findViewById(R.id.filter_title);
        filterSubtitle = v.findViewById(R.id.filter_subtitle);
        latestSectionTitle = v.findViewById(R.id.latest_section_title);
        latestSectionSub = v.findViewById(R.id.latest_section_sub);

        txtEmpty = v.findViewById(R.id.txt_empty);
        txtNoComments = v.findViewById(R.id.txt_no_comments);
        txtFeedError = v.findViewById(R.id.txt_feed_error);
        txtPageNumber = v.findViewById(R.id.txt_page_number);
        btnPrevPage = v.findViewById(R.id.btn_prev_page);
        btnNextPage = v.findViewById(R.id.btn_next_page);

        tabHome = v.findViewById(R.id.tab_home);
        tabAnime = v.findViewById(R.id.tab_anime);
        tabManga = v.findViewById(R.id.tab_manga);
        tabMovies = v.findViewById(R.id.tab_movies);

        editSearch = v.findViewById(R.id.edit_search);
        progressBar = v.findViewById(R.id.feed_progress);
        errorContainer = v.findViewById(R.id.feed_error);

        heroPager = v.findViewById(R.id.hero_pager);
        rvStrip = v.findViewById(R.id.rv_strip);
        rvFavorites = v.findViewById(R.id.rv_favorites);
        rvFeatured = v.findViewById(R.id.rv_featured);
        rvLatest = v.findViewById(R.id.rv_latest);
        rvComments = v.findViewById(R.id.rv_comments);

        rvStrip.setLayoutManager(new GridLayoutManager(getContext(), 3));
        rvFavorites.setLayoutManager(new GridLayoutManager(getContext(), 4));
        rvFeatured.setLayoutManager(new LinearLayoutManager(getContext()));
        rvLatest.setLayoutManager(new LinearLayoutManager(getContext()));
        rvComments.setLayoutManager(new LinearLayoutManager(getContext()));

        swipeRefresh.setColorSchemeResources(R.color.colorPrimary, R.color.search_purple);
    }

    private void setupListeners(View v) {
        tabHome.setOnClickListener(x -> switchFilter("", ""));
        tabAnime.setOnClickListener(x -> switchFilter("ANIME", ""));
        tabManga.setOnClickListener(x -> switchFilter("Manga", ""));
        tabMovies.setOnClickListener(x -> switchFilter("Peliculas", ""));

        ImageButton btnSearchGo = v.findViewById(R.id.btn_search_go);
        ImageButton btnSearchClose = v.findViewById(R.id.btn_search_close);
        MaterialButton btnRetry = v.findViewById(R.id.btn_feed_retry);

        editSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                btnSearchClose.setVisibility(s != null && s.length() > 0 ? View.VISIBLE : View.GONE);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        btnSearchGo.setOnClickListener(x -> executeSearch());
        btnSearchClose.setOnClickListener(x -> {
            editSearch.setText("");
            btnSearchClose.setVisibility(View.GONE);
            hideKeyboard();
            if (!currentQuery.isEmpty()) {
                switchFilter(currentLabel, "");
            }
        });

        editSearch.setOnEditorActionListener((textView, actionId, keyEvent) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH
                    || (keyEvent != null && keyEvent.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                executeSearch();
                return true;
            }
            return false;
        });

        swipeRefresh.setOnRefreshListener(() -> {
            loadFeed(false);
            loadComments();
        });

        btnRetry.setOnClickListener(x -> loadFeed(true));

        btnPrevPage.setOnClickListener(x -> {
            if (currentPage > 1) {
                currentPage--;
                loadFeed(true);
            }
        });

        btnNextPage.setOnClickListener(x -> {
            currentPage++;
            loadFeed(true);
        });

        v.findViewById(R.id.footer_about).setOnClickListener(x -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openAboutScreen();
            }
        });
        v.findViewById(R.id.footer_privacy).setOnClickListener(x -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openPrivacyScreen();
            }
        });
        v.findViewById(R.id.footer_web).setOnClickListener(x -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openWebFallback(Config.BLOG_BASE_URL + "/?m=0");
            }
        });
    }

    private void executeSearch() {
        String q = editSearch.getText().toString().trim();
        hideKeyboard();
        if (!q.isEmpty()) {
            switchFilter("", q);
        }
    }

    private void switchFilter(String label, String query) {
        currentLabel = label != null ? label : "";
        currentQuery = query != null ? query : "";
        currentPage = 1;
        updateActiveTabColors();
        loadFeed(true);
    }

    private void updateActiveTabColors() {
        applyPillStyle(tabHome, currentLabel.isEmpty() && currentQuery.isEmpty());
        applyPillStyle(tabAnime, "ANIME".equalsIgnoreCase(currentLabel));
        applyPillStyle(tabManga, "Manga".equalsIgnoreCase(currentLabel));
        applyPillStyle(tabMovies, "Peliculas".equalsIgnoreCase(currentLabel));
    }

    private void applyPillStyle(TextView tab, boolean active) {
        tab.setBackgroundResource(active ? R.drawable.bg_nav_pill_active : R.drawable.bg_nav_pill_inactive);
        tab.setTextColor(ContextCompat.getColor(requireContext(), active ? R.color.white : R.color.text_dark));
    }

    private void loadFeed(boolean showCenterSpinner) {
        errorContainer.setVisibility(View.GONE);
        if (showCenterSpinner) {
            progressBar.setVisibility(View.VISIBLE);
        }

        int startIndex = (currentPage - 1) * PAGE_SIZE + 1;
        BloggerRssRepository.fetchPosts(currentLabel, currentQuery, startIndex, PAGE_SIZE,
                new BloggerRssRepository.Callback<List<Post>>() {
                    @Override
                    public void onSuccess(List<Post> posts) {
                        if (!isAdded()) return;
                        progressBar.setVisibility(View.GONE);
                        swipeRefresh.setRefreshing(false);
                        renderPosts(posts);
                    }

                    @Override
                    public void onError(String message) {
                        if (!isAdded()) return;
                        progressBar.setVisibility(View.GONE);
                        swipeRefresh.setRefreshing(false);
                        if (allLatestPosts.isEmpty()) {
                            errorContainer.setVisibility(View.VISIBLE);
                            txtFeedError.setText(getString(R.string.error_loading_feed) + "\n(" + message + ")");
                        }
                    }
                });
    }

    private void renderPosts(List<Post> posts) {
        allLatestPosts.clear();
        allLatestPosts.addAll(posts);

        boolean isHome = currentLabel.isEmpty() && currentQuery.isEmpty() && currentPage == 1;
        homeSectionsContainer.setVisibility(isHome ? View.VISIBLE : View.GONE);
        filterHeader.setVisibility(isHome ? View.GONE : View.VISIBLE);

        if (!isHome) {
            String titleText = !currentQuery.isEmpty()
                    ? "\"" + currentQuery + "\""
                    : (currentLabel.isEmpty() ? getString(R.string.section_latest) : currentLabel);
            filterTitle.setText(titleText);
            filterSubtitle.setText(posts.size() + " entradas");
            latestSectionTitle.setText(titleText);
            latestSectionSub.setText(getString(R.string.section_latest_sub));
        } else {
            latestSectionTitle.setText(R.string.section_latest);
            latestSectionSub.setText(R.string.section_latest_sub);
        }

        if (posts.isEmpty()) {
            txtEmpty.setVisibility(View.VISIBLE);
            rvLatest.setAdapter(null);
            updatePagination(false);
            return;
        }

        txtEmpty.setVisibility(View.GONE);

        PostAdapters.OnPostClickListener onOpen = this::openPostWithAd;
        PostAdapters.OnPostShareListener onShare = this::sharePost;

        if (isHome) {
            // Hero slider (up to 5 posts, prefer posts with images first)
            List<Post> heroList = sortPreferringImages(posts);
            if (heroList.size() > 5) heroList = heroList.subList(0, 5);
            heroPager.setAdapter(new PostAdapters.HeroPagerAdapter(heroList, onOpen));
            setupHeroDots(heroList.size());

            // Flush 3-column strip (exact 3 items matching screenshot)
            List<Post> stripList = sortPreferringImages(posts);
            if (stripList.size() > 3) stripList = stripList.subList(0, 3);
            rvStrip.setAdapter(new PostAdapters.StripAdapter(stripList, onOpen, onShare));

            // Favorites 4-column poster row (exact 4 items matching screenshot)
            List<Post> favList = sortPreferringImages(posts);
            if (favList.size() > 4) favList = favList.subList(0, 4);
            rvFavorites.setAdapter(new PostAdapters.FavoritesAdapter(favList, onOpen));

            // Featured 16:9 wide cards (top 2 posts that have images, fallback to first 2)
            List<Post> featuredList = new ArrayList<>();
            for (Post p : posts) {
                if (p.hasImage() && featuredList.size() < 2) {
                    featuredList.add(p);
                }
            }
            if (featuredList.isEmpty()) {
                featuredList.addAll(posts.subList(0, Math.min(2, posts.size())));
            }
            rvFeatured.setAdapter(new PostAdapters.FeaturedAdapter(featuredList, onOpen));
        }

        rvLatest.setAdapter(new PostAdapters.LatestAdapter(posts, onOpen));
        updatePagination(posts.size() >= PAGE_SIZE);
        feedScroll.scrollTo(0, 0);
    }

    private List<Post> sortPreferringImages(List<Post> source) {
        List<Post> withImg = new ArrayList<>();
        List<Post> withoutImg = new ArrayList<>();
        for (Post p : source) {
            if (p.hasImage()) withImg.add(p);
            else withoutImg.add(p);
        }
        withImg.addAll(withoutImg);
        return withImg;
    }

    private void setupHeroDots(int count) {
        heroDots.removeAllViews();
        if (count <= 1) return;

        ImageView[] dots = new ImageView[count];
        int margin = (int) (4 * getResources().getDisplayMetrics().density);
        for (int i = 0; i < count; i++) {
            dots[i] = new ImageView(requireContext());
            dots[i].setImageResource(i == 0 ? R.drawable.bg_dot_active : R.drawable.bg_dot_inactive);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.setMargins(margin, 0, margin, 0);
            heroDots.addView(dots[i], params);
        }

        if (heroPageCallback != null) {
            heroPager.unregisterOnPageChangeCallback(heroPageCallback);
        }
        heroPageCallback = new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                if (!isAdded()) return;
                for (int i = 0; i < dots.length; i++) {
                    dots[i].setImageResource(i == position ? R.drawable.bg_dot_active : R.drawable.bg_dot_inactive);
                }
            }
        };
        heroPager.registerOnPageChangeCallback(heroPageCallback);
    }

    private void updatePagination(boolean hasMore) {
        txtPageNumber.setText(String.valueOf(currentPage));
        btnPrevPage.setVisibility(currentPage > 1 ? View.VISIBLE : View.GONE);
        btnNextPage.setVisibility(hasMore ? View.VISIBLE : View.GONE);
    }

    private void loadComments() {
        BloggerRssRepository.fetchComments(new BloggerRssRepository.Callback<List<Comment>>() {
            @Override
            public void onSuccess(List<Comment> comments) {
                if (!isAdded()) return;
                if (comments.isEmpty()) {
                    txtNoComments.setVisibility(View.VISIBLE);
                    rvComments.setAdapter(null);
                } else {
                    txtNoComments.setVisibility(View.GONE);
                    rvComments.setAdapter(new PostAdapters.CommentsAdapter(comments));
                }
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                txtNoComments.setVisibility(View.VISIBLE);
            }
        });
    }

    private void openPostWithAd(Post post) {
        if (getActivity() == null) return;
        AdsManager.getInstance().showInterAdOnClick(getActivity(), type -> {
            if (!isAdded() || getActivity() == null) return;
            requireActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, PostDetailFragment.newInstance(post))
                    .addToBackStack("post_detail")
                    .commit();
        }, "open_post");
    }

    private void sharePost(Post post) {
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_SUBJECT, post.getTitle());
        intent.putExtra(Intent.EXTRA_TEXT, post.getTitle() + "\n\n" + post.getLink());
        startActivity(Intent.createChooser(intent, getString(R.string.btn_share)));
    }

    private void hideKeyboard() {
        if (getActivity() == null) return;
        InputMethodManager imm = (InputMethodManager) getActivity().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(editSearch.getWindowToken(), 0);
        }
    }

    @Override
    public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater menuInflater) {
        menu.clear();
        menuInflater.inflate(R.menu.menu, menu);
    }

    @Override
    public boolean onMenuItemSelected(@NonNull MenuItem menuItem) {
        if (menuItem.getItemId() == R.id.refresh) {
            loadFeed(true);
            loadComments();
            return true;
        }
        return false;
    }

    private ActionBar getActionBar() {
        FragmentActivity activity = getActivity();
        if (activity instanceof MainActivity) {
            return ((MainActivity) activity).getSupportActionBar();
        }
        return null;
    }
}

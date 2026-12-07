package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.GuestAccountStore.Channel;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;

public class GuestChannelPostsActivity extends BaseFragment {
    private static final int FAVORITE = 1;
    private static final String PREVIEW_PREFIX = "https://t.me/s/";
    private final String username;
    private String channelTitle;
    private int requestId;

    GuestChannelPostsActivity(Channel channel) {
        username = channel.username;
        channelTitle = channel.title;
    }

    @Override
    public View createView(Context context) {
        actionBar.setTitle(channelTitle);
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        ActionBarMenuItem favorite = actionBar.createMenu().addItem(FAVORITE, R.drawable.msg_fave);
        updateFavorite(favorite);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                } else if (id == FAVORITE) {
                    if (GuestAccountStore.getInstance().toggleFavorite(new Channel(channelTitle, username))) {
                        updateFavorite(favorite);
                    } else {
                        Toast.makeText(context, getString(R.string.GuestStorageError), Toast.LENGTH_SHORT).show();
                    }
                }
            }
        });

        FrameLayout root = new FrameLayout(context);
        root.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundWhite));
        fragmentView = root;

        ScrollView scroll = new ScrollView(context);
        LinearLayout posts = new LinearLayout(context);
        posts.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(posts, LayoutHelper.createScroll(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP));
        root.addView(scroll, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        TextView status = new TextView(context);
        status.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteGrayText));
        status.setTextSize(15);
        status.setGravity(Gravity.CENTER);
        status.setPadding(dp(24), dp(12), dp(24), dp(12));
        root.addView(status, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER));
        loadPosts(root, posts, status);
        return root;
    }

    private void loadPosts(FrameLayout root, LinearLayout posts, TextView status) {
        int currentRequest = ++requestId;
        status.setText(getString(R.string.Loading));
        status.setOnClickListener(null);
        status.setClickable(false);
        status.setVisibility(View.VISIBLE);
        Utilities.globalQueue.postRunnable(() -> {
            try {
                Document page = Jsoup.connect(PREVIEW_PREFIX + username)
                        .followRedirects(false)
                        .maxBodySize(2 * 1024 * 1024)
                        .timeout(15000)
                        .get();
                Element titleNode = page.selectFirst("meta[property=og:title]");
                String title = titleNode == null ? "" : titleNode.attr("content");
                ArrayList<Post> channelPosts = readPosts(page);
                AndroidUtilities.runOnUIThread(() -> {
                    if (requestId == currentRequest && fragmentView == root) {
                        showPosts(posts, status, title, channelPosts);
                    }
                });
            } catch (IOException e) {
                AndroidUtilities.runOnUIThread(() -> {
                    if (requestId == currentRequest && fragmentView == root) {
                        status.setText(getString(R.string.GuestChannelUnavailable) + "\n" + getString(R.string.Retry));
                        status.setOnClickListener(view -> loadPosts(root, posts, status));
                    }
                });
            }
        });
    }

    private ArrayList<Post> readPosts(Document page) {
        ArrayList<Post> posts = new ArrayList<>();
        for (Element message : page.select(".tgme_widget_message[data-post]")) {
            String[] path = message.attr("data-post").split("/", 2);
            if (path.length != 2 || !username.equalsIgnoreCase(path[0]) || !path[1].matches("[0-9]+")) {
                continue;
            }
            Element text = message.selectFirst(".tgme_widget_message_text");
            Element time = message.selectFirst("time[datetime]");
            String date = time == null ? "" : time.attr("datetime").split("T", 2)[0];
            posts.add(new Post(path[1], text == null ? "" : text.wholeText().trim(), date));
        }
        Collections.reverse(posts);
        return posts;
    }

    private void showPosts(LinearLayout list, TextView status, String title, ArrayList<Post> posts) {
        if (!title.isEmpty()) {
            channelTitle = title;
            actionBar.setTitle(channelTitle);
        }
        if (posts.isEmpty()) {
            status.setText(getString(R.string.GuestChannelNoPosts));
            return;
        }
        status.setVisibility(View.GONE);
        for (Post post : posts) {
            addPost(list, post);
        }
        if (!GuestAccountStore.getInstance().recordVisit(new Channel(channelTitle, username))) {
            Toast.makeText(list.getContext(), getString(R.string.GuestStorageError), Toast.LENGTH_SHORT).show();
        }
    }

    private void updateFavorite(ActionBarMenuItem item) {
        boolean saved = GuestAccountStore.getInstance().isFavorite(username);
        item.setIcon(saved ? R.drawable.msg_unfave : R.drawable.msg_fave);
        item.setContentDescription(getString(saved ? R.string.GuestRemoveFavorite : R.string.GuestAddFavorite));
    }

    private void addPost(LinearLayout list, Post post) {
        Context context = list.getContext();
        LinearLayout item = new LinearLayout(context);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setPadding(dp(16), dp(12), dp(16), dp(8));
        list.addView(item, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        if (!post.date.isEmpty()) {
            TextView date = new TextView(context);
            date.setText(post.date);
            date.setTextSize(13);
            date.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteGrayText));
            item.addView(date, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        }

        TextView body = new TextView(context);
        body.setText(post.text.isEmpty() ? getString(R.string.GuestChannelMediaPost) : post.text);
        body.setTextSize(16);
        body.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText));
        body.setTextIsSelectable(true);
        item.addView(body, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 6, 0, 0));

        TextView open = new TextView(context);
        open.setText(getString(R.string.GuestChannelOpenOriginal));
        open.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteBlueText4));
        open.setGravity(Gravity.CENTER_VERTICAL);
        open.setMinHeight(dp(48));
        open.setOnClickListener(view -> Browser.openUrlInSystemBrowser(context, PREVIEW_PREFIX + username + "/" + post.id));
        item.addView(open, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));

        View divider = new View(context);
        divider.setBackgroundColor(getThemedColor(Theme.key_divider));
        list.addView(divider, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1));
    }

    @Override
    public void onFragmentDestroy() {
        requestId++;
        super.onFragmentDestroy();
    }

    private static class Post {
        final String id;
        final String text;
        final String date;

        Post(String id, String text, String date) {
            this.id = id;
            this.text = text;
            this.date = date;
        }
    }
}

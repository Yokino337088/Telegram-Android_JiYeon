package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

import java.util.ArrayList;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class GuestChannelsActivity extends BaseFragment {
    private static final String CHANNEL = "[a-zA-Z][a-zA-Z0-9_]{0,31}";
    private static final Pattern USERNAME = Pattern.compile("@?(" + CHANNEL + ")");
    private static final Pattern CHANNEL_LINK = Pattern.compile(
            "(?:https?://)?t\\.me/(?:s/)?(" + CHANNEL + ")(?:/[0-9]+)?/?(?:[?#].*)?",
            Pattern.CASE_INSENSITIVE);
    private static final Channel[] DIRECTORY = {
            new Channel("Telegram News", "telegram"),
            new Channel("Telegram Tips", "TelegramTips"),
            new Channel("Telegram Contests", "contest"),
            new Channel("BotNews", "BotNews"),
            new Channel("Telegram Info", "tginfo"),
            new Channel("Pavel Durov", "durov"),
            new Channel("Павел Дуров", "durov_russia"),
            new Channel("Noticias de Telegram", "TelegramES")
    };

    private final ArrayList<Channel> results = new ArrayList<>();
    private String query = "";

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setTitle(getString(R.string.GuestChannelsTitle));
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundWhite));
        root.setFocusableInTouchMode(true);
        fragmentView = root;

        TextView description = new TextView(context);
        description.setText(getString(R.string.GuestChannelsDescription));
        description.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteGrayText));
        description.setTextSize(14);
        description.setPadding(dp(16), dp(12), dp(16), dp(4));
        root.addView(description, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        EditText search = new EditText(context);
        search.setSingleLine(true);
        search.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        search.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        search.setTextSize(16);
        search.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText));
        search.setHintTextColor(getThemedColor(Theme.key_windowBackgroundWhiteHintText));
        search.setHint(getString(R.string.GuestChannelHint));
        search.setText(query);
        root.addView(search, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 16, 0, 16, 8));

        FrameLayout resultArea = new FrameLayout(context);
        root.addView(resultArea, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        ListView list = new ListView(context);
        list.setSelector(Theme.createSelectorDrawable(getThemedColor(Theme.key_listSelector)));
        resultArea.addView(list, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        TextView empty = new TextView(context);
        empty.setGravity(Gravity.CENTER);
        empty.setPadding(dp(16), 0, dp(16), 0);
        empty.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteGrayText));
        empty.setText(getString(R.string.GuestChannelNoResults));
        resultArea.addView(empty, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER));
        list.setEmptyView(empty);

        ChannelAdapter adapter = new ChannelAdapter();
        updateResults(query);
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) -> openChannel(results.get(position), search));
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
                query = text.toString();
                updateResults(query);
                adapter.notifyDataSetChanged();
            }

            @Override
            public void afterTextChanged(Editable text) {}
        });
        search.setOnEditorActionListener((view, action, event) -> {
            if (action == EditorInfo.IME_ACTION_SEARCH) {
                if (results.size() == 1) {
                    openChannel(results.get(0), search);
                } else {
                    AndroidUtilities.hideKeyboard(search);
                }
                return true;
            }
            return false;
        });
        root.requestFocus();
        return root;
    }

    private void updateResults(String input) {
        results.clear();
        String trimmed = input.trim();
        String term = trimmed.toLowerCase(Locale.ROOT);
        Matcher direct = USERNAME.matcher(trimmed);
        Matcher link = CHANNEL_LINK.matcher(trimmed);
        String username = direct.matches() ? direct.group(1) : link.matches() ? link.group(1) : null;

        for (Channel channel : DIRECTORY) {
            if (channel.username.equalsIgnoreCase(username)
                    || channel.title.toLowerCase(Locale.ROOT).contains(term)
                    || channel.username.toLowerCase(Locale.ROOT).contains(term)) {
                results.add(channel);
            }
        }
        if (username != null) {
            for (Channel result : results) {
                if (result.username.equalsIgnoreCase(username)) {
                    return;
                }
            }
            results.add(new Channel(LocaleController.formatString(R.string.GuestChannelOpenPublic, username), username));
        }
    }

    private void openChannel(Channel channel, EditText search) {
        AndroidUtilities.hideKeyboard(search);
        search.clearFocus();
        presentFragment(new GuestChannelPostsActivity(channel.username));
    }

    private static class Channel {
        final String title;
        final String username;

        Channel(String title, String username) {
            this.title = title;
            this.username = username;
        }
    }

    private class ChannelAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return results.size();
        }

        @Override
        public Channel getItem(int position) {
            return results.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            ChannelRow row = convertView == null ? new ChannelRow(parent.getContext()) : (ChannelRow) convertView;
            Channel channel = getItem(position);
            row.title.setText(channel.title);
            row.username.setText("@" + channel.username);
            return row;
        }
    }

    private class ChannelRow extends LinearLayout {
        final TextView title;
        final TextView username;

        ChannelRow(Context context) {
            super(context);
            setOrientation(VERTICAL);
            setPadding(dp(16), dp(10), dp(16), dp(10));
            title = new TextView(context);
            title.setTextSize(16);
            title.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText));
            addView(title, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            username = new TextView(context);
            username.setTextSize(14);
            username.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteGrayText));
            addView(username, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        }
    }
}

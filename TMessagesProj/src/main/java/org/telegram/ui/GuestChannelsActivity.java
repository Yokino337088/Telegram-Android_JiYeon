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
import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.GuestAccountStore.Channel;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class GuestChannelsActivity extends BaseFragment {
    private static final int EXIT_GUEST = 1;
    private static final int SIGN_IN = 2;
    private static final String CHANNEL = GuestAccountStore.USERNAME_PATTERN;
    private static final Pattern USERNAME = Pattern.compile("@?(" + CHANNEL + ")");
    private static final Pattern CHANNEL_LINK = Pattern.compile(
            "(?:https?://)?t\\.me/(?:s/)?(" + CHANNEL + ")(?:/[0-9]+)?/?(?:[?#].*)?",
            Pattern.CASE_INSENSITIVE);
    private static final List<Channel> DIRECTORY = Arrays.asList(
            new Channel("Telegram News", "telegram"),
            new Channel("Telegram Tips", "TelegramTips"),
            new Channel("Telegram Contests", "contest"),
            new Channel("BotNews", "BotNews"),
            new Channel("Telegram Info", "tginfo"),
            new Channel("Pavel Durov", "durov"),
            new Channel("Павел Дуров", "durov_russia"),
            new Channel("Noticias de Telegram", "TelegramES")
    );

    private enum Section {
        DIRECTORY(R.string.GuestDirectory, R.string.GuestChannelNoResults),
        FAVORITES(R.string.GuestFavorites, R.string.GuestFavoritesEmpty),
        HISTORY(R.string.GuestHistory, R.string.GuestHistoryEmpty);

        final int title;
        final int emptyMessage;

        Section(int title, int emptyMessage) {
            this.title = title;
            this.emptyMessage = emptyMessage;
        }
    }

    private final ArrayList<Channel> results = new ArrayList<>();
    private String query = "";
    private Section section = Section.DIRECTORY;
    private ChannelAdapter adapter;
    private TextView empty;

    @Override
    public View createView(Context context) {
        actionBar.setTitle(getString(R.string.GuestChannelsTitle));
        actionBar.setSubtitle(getString(R.string.GuestAccount));
        ActionBarMenuItem more = actionBar.createMenu().addItem(0, R.drawable.ic_ab_other);
        more.setContentDescription(getString(R.string.AccDescrMoreOptions));
        more.addSubItem(SIGN_IN, getString(R.string.GuestSignIn));
        more.addSubItem(EXIT_GUEST, getString(R.string.GuestExit));
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == SIGN_IN) {
                    leaveGuest(new LoginActivity(), context);
                } else if (id == EXIT_GUEST) {
                    leaveGuest(new IntroActivity(), context);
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

        LinearLayout tabs = new LinearLayout(context);
        for (Section item : Section.values()) {
            TextView tab = new TextView(context);
            tab.setText(getString(item.title));
            tab.setGravity(Gravity.CENTER);
            tab.setTextSize(14);
            tab.setBackground(Theme.createSelectorDrawable(getThemedColor(Theme.key_listSelector)));
            tab.setOnClickListener(view -> {
                if (section != item) {
                    section = item;
                    updateTabs(tabs);
                    search.setText("");
                    AndroidUtilities.hideKeyboard(search);
                    search.clearFocus();
                    refreshResults();
                }
            });
            tabs.addView(tab, new LinearLayout.LayoutParams(0, dp(48), 1));
        }
        updateTabs(tabs);
        root.addView(tabs, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        FrameLayout resultArea = new FrameLayout(context);
        root.addView(resultArea, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        ListView list = new ListView(context);
        list.setSelector(Theme.createSelectorDrawable(getThemedColor(Theme.key_listSelector)));
        resultArea.addView(list, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        empty = new TextView(context);
        empty.setGravity(Gravity.CENTER);
        empty.setPadding(dp(16), 0, dp(16), 0);
        empty.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteGrayText));
        resultArea.addView(empty, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER));
        list.setEmptyView(empty);

        adapter = new ChannelAdapter();
        list.setAdapter(adapter);
        refreshResults();
        list.setOnItemClickListener((parent, view, position, id) -> openChannel(results.get(position), search));
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
                query = text.toString();
                refreshResults();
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

    @Override
    public void onResume() {
        super.onResume();
        if (adapter != null) {
            refreshResults();
        }
    }

    private void updateTabs(LinearLayout tabs) {
        for (int i = 0; i < tabs.getChildCount(); i++) {
            TextView tab = (TextView) tabs.getChildAt(i);
            boolean selected = i == section.ordinal();
            tab.setSelected(selected);
            tab.setTextColor(getThemedColor(selected ? Theme.key_windowBackgroundWhiteBlueText4
                    : Theme.key_windowBackgroundWhiteGrayText));
        }
    }

    private void refreshResults() {
        empty.setText(getString(section.emptyMessage));
        results.clear();
        String trimmed = query.trim();
        String term = trimmed.toLowerCase(Locale.ROOT);
        Matcher direct = USERNAME.matcher(trimmed);
        Matcher link = CHANNEL_LINK.matcher(trimmed);
        String username = direct.matches() ? direct.group(1) : link.matches() ? link.group(1) : null;

        List<Channel> channels;
        GuestAccountStore account = GuestAccountStore.getInstance();
        if (section == Section.FAVORITES) {
            channels = account.getFavorites();
        } else if (section == Section.HISTORY) {
            channels = account.getHistory();
        } else {
            channels = DIRECTORY;
        }
        boolean foundUsername = false;
        for (Channel channel : channels) {
            if (channel.username.equalsIgnoreCase(username)
                    || channel.title.toLowerCase(Locale.ROOT).contains(term)
                    || channel.username.toLowerCase(Locale.ROOT).contains(term)) {
                results.add(channel);
                foundUsername |= channel.username.equalsIgnoreCase(username);
            }
        }
        if (section == Section.DIRECTORY && username != null && !foundUsername) {
            results.add(new Channel(LocaleController.formatString(R.string.GuestChannelOpenPublic, username), username));
        }
        adapter.notifyDataSetChanged();
    }

    private void openChannel(Channel channel, EditText search) {
        AndroidUtilities.hideKeyboard(search);
        search.clearFocus();
        presentFragment(new GuestChannelPostsActivity(channel));
    }

    private void leaveGuest(BaseFragment next, Context context) {
        GuestAccountStore account = GuestAccountStore.getInstance();
        if (!account.setActive(false)) {
            Toast.makeText(context, getString(R.string.GuestStorageError), Toast.LENGTH_SHORT).show();
        } else if (!presentFragment(next, true)) {
            account.setActive(true);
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

package in.dainwi.hum;

import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.AbsListView;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.SectionIndexer;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Everything on the phone: songs, albums, artists and playlists, with search on top and the current song at the bottom. */
final class LibraryPage extends LinearLayout {
    private static final int SONGS = 0;
    private static final int ALBUMS = 1;
    private static final int ARTISTS = 2;
    private static final int PLAYLISTS = 3;
    private static final int PATIENCE = 4;
    private static final int[] TABS = {R.string.songs, R.string.albums, R.string.artists, R.string.playlists};

    private final MusicActivity host;
    private final Look look;
    private final Player player;

    private final LinearLayout top;
    private final EditText search;
    private final TextView[] tabs = new TextView[TABS.length];
    private final LinearLayout groupTop;
    private final TextView groupBack;
    private final TextView groupName;
    private final TextView groupDetail;
    private final LinearLayout groupActions;
    private final TextView welcome;
    private final TextView message;
    private final TextView allow;
    private final ListView rows;
    private final MiniBar bar;
    private final Rows adapter = new Rows();

    private int tab = SONGS;
    private Group group;
    /** The places Back returns to, the latest last. */
    private final List<Place> before = new ArrayList<Place>();
    private int waited;
    private boolean typing;
    private int navigation;
    private int keyboard;

    /** What the rows show: an action on the first row or none, then songs or groups. */
    private String action;
    /** The song that is marked in the rows, by its key. */
    private String marked = "";
    private List<?> things = Collections.emptyList();

    LibraryPage(final MusicActivity host, final Look look, final Player player) {
        super(host);
        this.host = host;
        this.look = look;
        this.player = player;
        setOrientation(VERTICAL);

        search = new EditText(host);
        look.dress(search, 28, look.ink);
        search.setHint(R.string.search);
        search.setHintTextColor(look.soft);
        search.setBackground(null);
        search.setPadding(look.dp(Look.MARGIN), 0, look.dp(Look.MARGIN), 0);
        search.setGravity(Gravity.CENTER_VERTICAL);
        search.setSingleLine();
        search.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        search.setImeOptions(EditorInfo.IME_ACTION_SEARCH | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        search.setImportantForAutofill(IMPORTANT_FOR_AUTOFILL_NO);

        LinearLayout tabLine = new LinearLayout(host);
        tabLine.setPadding(look.dp(Look.MARGIN), 0, look.dp(Look.MARGIN), 0);
        for (int i = 0; i < TABS.length; i++) {
            final int number = i;
            tabs[i] = look.sharing(20, look.soft);
            tabs[i].setText(TABS[i]);
            tabs[i].setOnClickListener(new OnClickListener() {
                @Override public void onClick(View view) {
                    openTab(number);
                }
            });
            if (i > 0) tabLine.addView(new View(host), new LayoutParams(0, 1, 1));
            tabLine.addView(tabs[i], new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
        }
        top = new LinearLayout(host);
        top.setOrientation(VERTICAL);
        top.addView(search, new LayoutParams(LayoutParams.MATCH_PARENT, look.dp(72)));
        top.addView(rule());
        top.addView(tabLine);

        ImageView arrow = look.button(R.drawable.back, R.string.close, look.soft);
        groupBack = look.word(18, look.soft);
        groupBack.setPadding(look.dp(4), 0, look.dp(16), 0);
        LinearLayout backLine = new LinearLayout(host);
        backLine.setPadding(look.dp(Look.MARGIN - 8), 0, 0, 0);
        backLine.addView(arrow, new LayoutParams(look.dp(20), look.dp(Look.ROW)));
        backLine.addView(groupBack, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
        groupName = look.text(32, look.ink);
        groupName.setMaxLines(2);
        groupName.setEllipsize(TextUtils.TruncateAt.END);
        groupName.setPadding(look.dp(Look.MARGIN), 0, look.dp(Look.MARGIN), 0);
        groupName.setAccessibilityHeading(true);
        groupDetail = look.line(18, look.soft);
        groupDetail.setPadding(look.dp(Look.MARGIN), look.dp(6), look.dp(Look.MARGIN), 0);
        TextView playAll = look.word(21, look.clayText);
        playAll.setText(R.string.play);
        TextView shuffleAll = look.word(21, look.clayText);
        shuffleAll.setText(R.string.shuffle);
        shuffleAll.setPadding(0, 0, look.dp(Look.MARGIN), 0);
        groupActions = new LinearLayout(host);
        groupActions.addView(playAll, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
        groupActions.addView(shuffleAll, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
        groupTop = new LinearLayout(host);
        groupTop.setOrientation(VERTICAL);
        groupTop.addView(backLine);
        groupTop.addView(groupName);
        groupTop.addView(groupDetail);
        groupTop.addView(groupActions);
        groupTop.addView(rule());
        groupTop.setVisibility(GONE);

        welcome = look.text(60, look.ink);
        welcome.setText(R.string.app_name);
        welcome.setPadding(look.dp(Look.MARGIN - 2), look.dp(64), look.dp(Look.MARGIN), 0);
        message = look.text(20, look.soft);
        message.setLineSpacing(0, 1.35f);
        message.setPadding(look.dp(Look.MARGIN), look.dp(24), look.dp(Look.MARGIN), look.dp(8));
        allow = look.word(22, look.clayText);

        rows = new ListView(host);
        rows.setDivider(null);
        rows.setDividerHeight(0);
        rows.setSelector(new ColorDrawable(Color.TRANSPARENT));
        rows.setVerticalScrollBarEnabled(false);
        rows.setFastScrollEnabled(true);
        rows.setClipToPadding(false);
        rows.setAdapter(adapter);

        bar = new MiniBar(host, look, player);

        addView(top);
        addView(groupTop);
        addView(welcome);
        addView(message);
        addView(allow);
        addView(rows, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1));
        addView(bar);

        OnClickListener back = new OnClickListener() {
            @Override public void onClick(View view) {
                closeGroup();
            }
        };
        arrow.setOnClickListener(back);
        groupBack.setOnClickListener(back);
        playAll.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View view) {
                player.playback().setShuffle(false);
                player.playback().playFrom(group.songs, 0);
            }
        });
        shuffleAll.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View view) {
                player.shuffle(group.songs);
            }
        });
        allow.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View view) {
                host.askToRead();
            }
        });
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence text, int start, int count, int after) {
            }

            @Override public void onTextChanged(CharSequence text, int start, int before, int count) {
            }

            @Override public void afterTextChanged(Editable text) {
                refresh();
                rows.setSelection(0);
            }
        });
        search.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override public boolean onEditorAction(TextView view, int action, KeyEvent key) {
                hideKeyboard();
                return true;
            }
        });
        rows.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                tapped(position);
            }
        });
        rows.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                return held(position);
            }
        });
        rows.setOnScrollListener(new AbsListView.OnScrollListener() {
            @Override public void onScrollStateChanged(AbsListView view, int state) {
                if (state == SCROLL_STATE_TOUCH_SCROLL) hideKeyboard();
            }

            @Override public void onScroll(AbsListView view, int first, int visible, int total) {
            }
        });
    }

    private View rule() {
        View rule = new View(host);
        rule.setBackgroundColor(look.line);
        LayoutParams line = new LayoutParams(LayoutParams.MATCH_PARENT, Math.max(1, look.dp(1)));
        line.leftMargin = look.dp(Look.MARGIN);
        line.rightMargin = look.dp(Look.MARGIN);
        rule.setLayoutParams(line);
        return rule;
    }

    // What is shown

    /** Draws the library again after a change: new songs, another tab, a search or an edited playlist. */
    void refresh() {
        Library library = player.library();
        boolean allowed = player.mayRead();
        String query = search.getText().toString().trim();
        action = null;
        things = Collections.emptyList();
        if (allowed && library != null) {
            if (group != null) group = again(library, group);
            if (group == null) before.clear();
            if (group != null) {
                things = group.songs;
            } else if (tab == SONGS) {
                things = library.songs.search(query);
                if (query.isEmpty() && things.size() > 1) action = host.getString(R.string.shuffle_all, Times.songs(things.size()));
            } else if (tab == ALBUMS) {
                things = library.albums.search(query);
            } else if (tab == ARTISTS) {
                things = library.artists.search(query);
            } else {
                things = playlists(query);
                if (query.isEmpty()) action = host.getString(R.string.new_playlist);
            }
        }
        boolean hasMusic = library != null && !library.songs.all().isEmpty();
        top.setVisibility(allowed && (hasMusic || library == null) && group == null ? VISIBLE : GONE);
        groupTop.setVisibility(group != null ? VISIBLE : GONE);
        welcome.setVisibility(allowed && (hasMusic || library == null) ? GONE : VISIBLE);
        for (int i = 0; i < tabs.length; i++) tabs[i].setTextColor(look.touchable(i == tab ? look.ink : look.soft));
        if (group != null) {
            Place back = before.get(before.size() - 1);
            groupBack.setText(back.group == null ? host.getString(TABS[back.tab]) : back.group.name);
            groupName.setText(group.name);
            groupDetail.setText(tab == ALBUMS ? group.detail + ", " + Times.songs(group.songs.size()) : group.detail);
            groupActions.setVisibility(group.songs.isEmpty() ? GONE : VISIBLE);
        }
        String text = !allowed ? host.getString(R.string.about)
                : library == null ? waited < PATIENCE ? null : host.getString(R.string.reading)
                : !hasMusic ? host.getString(R.string.no_music)
                : group != null && group.songs.isEmpty() ? host.getString(R.string.playlist_empty)
                : things.isEmpty() && action == null ? host.getString(R.string.no_match, query) : null;
        if (text != null) message.setText(text);
        message.setVisibility(text == null ? GONE : VISIBLE);
        allow.setText(host.isRefused() ? R.string.allow_settings : R.string.allow);
        allow.setVisibility(allowed ? GONE : VISIBLE);
        adapter.notifyDataSetChanged();
        refreshBar();
    }

    private List<Group> playlists(String query) {
        List<Group> found = new ArrayList<Group>();
        String wanted = new Name(query).text;
        for (Group list : player.playlistGroups()) {
            if (query.isEmpty() || new Name(list.name).rank(wanted) < Name.NO_MATCH) found.add(list);
        }
        return found;
    }

    /** The same group in a new read of the phone, or null when it has gone. */
    private Group again(Library library, Group old) {
        List<Group> now = tab == ALBUMS ? library.albums.all() : tab == ARTISTS ? library.artists.all() : player.playlistGroups();
        for (Group candidate : now) {
            if (!candidate.name.equals(old.name)) continue;
            if (tab != ALBUMS || candidate.songs.get(0).albumId == old.songs.get(0).albumId) return candidate;
        }
        return null;
    }

    /** Follows the music: the bar, and the clay that marks the current song in the list. */
    void refreshBar() {
        bar.refresh();
        bar.setVisibility(player.playback().current() != null && !typing ? VISIBLE : GONE);
        fitRows();
    }

    /** The rows are only filled again when another song has to be marked. */
    void refreshSong() {
        refreshBar();
        Song current = player.playback().current();
        String now = current == null ? "" : current.key;
        if (now.equals(marked)) return;
        marked = now;
        adapter.notifyDataSetChanged();
    }

    /** Called twice a second. The first read is usually too quick to need explaining. */
    void tick() {
        bar.tick();
        if (player.library() == null && player.mayRead() && ++waited == PATIENCE) refresh();
    }

    boolean isOnBar(float y) {
        return bar.getVisibility() == VISIBLE && y >= bar.getTop();
    }

    // Moving around

    int tab() {
        return tab;
    }

    void openTab(int number) {
        if (tab == number && group == null) return;
        tab = number;
        group = null;
        before.clear();
        hideKeyboard();
        refresh();
        rows.setSelection(0);
    }

    private void openGroup(int number, Group chosen) {
        // Rows are counted from below the list's own padding.
        int offset = rows.getChildCount() > 0 ? rows.getChildAt(0).getTop() - rows.getPaddingTop() : 0;
        before.add(new Place(tab, group, rows.getFirstVisiblePosition(), offset));
        tab = number;
        group = chosen;
        hideKeyboard();
        refresh();
        rows.setSelection(0);
    }

    private void closeGroup() {
        Place back = before.remove(before.size() - 1);
        tab = back.tab;
        group = back.group;
        refresh();
        rows.setSelectionFromTop(back.row, back.offset);
    }

    void showAlbum(Group album) {
        openGroup(ALBUMS, album);
    }

    void showArtist(Group artist) {
        openGroup(ARTISTS, artist);
    }

    /** Returns false when there is nothing left to close here. */
    boolean goBack() {
        if (group != null) closeGroup();
        else if (search.length() > 0) search.setText("");
        else if (tab != SONGS) openTab(SONGS);
        else return false;
        return true;
    }

    private void tapped(int position) {
        if (action != null && position == 0) {
            if (tab == SONGS) player.shuffle(player.library().songs.all()); else host.showNewPlaylist(null);
            return;
        }
        Object thing = things.get(position - (action == null ? 0 : 1));
        if (thing instanceof Group) {
            openGroup(tab, (Group) thing);
            return;
        }
        Song song = (Song) thing;
        Song current = player.playback().current();
        hideKeyboard();
        if (current != null && current.key.equals(song.key)) {
            host.openSong();
            return;
        }
        // A song found by searching plays on through the whole library, not just through the results.
        List<Song> line = group != null ? group.songs : player.library().songs.all();
        player.playback().playFrom(line, line.indexOf(song));
    }

    private boolean held(int position) {
        if (action != null && position == 0) return false;
        Object thing = things.get(position - (action == null ? 0 : 1));
        hideKeyboard();
        if (thing instanceof Song) {
            boolean own = group != null && tab == PLAYLISTS && !group.name.equals(host.getString(R.string.recent));
            host.showSongOptions((Song) thing, own ? group.name : null);
            return true;
        }
        String name = ((Group) thing).name;
        if (tab != PLAYLISTS || !player.playlistNames().contains(name)) return false;
        host.showPlaylistOptions(name);
        return true;
    }

    private void hideKeyboard() {
        host.getSystemService(InputMethodManager.class).hideSoftInputFromWindow(search.getWindowToken(), 0);
        search.clearFocus();
    }

    // Edges of the screen

    void fit(int left, int statusBar, int right, int navigationBar, int keyboardHeight) {
        setPadding(left, statusBar, right, 0);
        navigation = navigationBar;
        keyboard = keyboardHeight;
        typing = keyboard > navigation;
        bar.setPadding(0, 0, 0, navigation);
        refreshBar();
    }

    private void fitRows() {
        boolean covered = bar.getVisibility() == VISIBLE;
        rows.setPadding(0, look.dp(4), 0, covered ? look.dp(16) : Math.max(navigation, keyboard) + look.dp(24));
    }

    /** Somewhere to return to: a tab or a group, scrolled to a row. */
    private static final class Place {
        final int tab;
        final Group group;
        final int row;
        final int offset;

        Place(int tab, Group group, int row, int offset) {
            this.tab = tab;
            this.group = group;
            this.row = row;
            this.offset = offset;
        }
    }

    private final class Rows extends BaseAdapter implements SectionIndexer {
        @Override public int getCount() {
            return things.size() + (action == null ? 0 : 1);
        }

        @Override public Object getItem(int position) {
            return position;
        }

        @Override public long getItemId(int position) {
            return position;
        }

        @Override public View getView(int position, View reused, ViewGroup parent) {
            Row row = reused == null ? new Row() : (Row) reused;
            int place = position - (action == null ? 0 : 1);
            if (place < 0) row.show("", action, "", look.clayText);
            else if (things.get(place) instanceof Group) showGroup(row, place, (Group) things.get(place));
            else showSong(row, place, (Song) things.get(place));
            return row;
        }

        private void showGroup(Row row, int place, Group group) {
            row.show(letter(place), group.name, group.detail, look.ink);
        }

        private void showSong(Row row, int place, Song song) {
            Song current = player.playback().current();
            boolean now = current != null && current.key.equals(song.key);
            String detail = group == null || tab == PLAYLISTS ? song.artist : tab == ALBUMS ? Times.clock(song.duration) : song.album;
            row.show(letter(place), song.title, detail, now ? look.clay : look.ink);
        }

        private String letter(int place) {
            Shelf<?> shelf = shelf();
            return shelf == null ? "" : shelf.letterAt(place);
        }

        /** The shelf whose letters apply, or null where the order isn't alphabetical. */
        private Shelf<?> shelf() {
            Library library = player.library();
            if (library == null || group != null || search.length() > 0) return null;
            return tab == SONGS ? library.songs : tab == ALBUMS ? library.albums : tab == ARTISTS ? library.artists : null;
        }

        @Override public Object[] getSections() {
            Shelf<?> shelf = shelf();
            return shelf == null ? new String[0] : shelf.letters();
        }

        @Override public int getPositionForSection(int section) {
            Shelf<?> shelf = shelf();
            return shelf == null ? 0 : shelf.positionOf(section) + (action == null ? 0 : 1);
        }

        @Override public int getSectionForPosition(int position) {
            Shelf<?> shelf = shelf();
            return shelf == null ? 0 : shelf.sectionAt(Math.max(0, position - (action == null ? 0 : 1)));
        }
    }

    /** A name and a detail, with the first letter hanging in the margin like the index of a book. */
    private final class Row extends LinearLayout {
        private final TextView letter = look.text(16, look.soft);
        private final TextView name = look.line(22, look.ink);
        private final TextView detail = look.line(16, look.soft);

        private int colour;

        Row() {
            super(host);
            setOrientation(VERTICAL);
            setGravity(Gravity.CENTER_VERTICAL);
            setMinimumHeight(look.dp(66));
            setPadding(0, 0, look.dp(Look.MARGIN), 0);
            letter.setGravity(Gravity.END);
            letter.setPadding(0, 0, look.dp(10), 0);
            letter.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            detail.setPadding(0, look.dp(5), 0, 0);
            LinearLayout first = new LinearLayout(host);
            first.addView(letter, new LayoutParams(look.dp(Look.MARGIN), LayoutParams.WRAP_CONTENT));
            first.addView(name, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
            addView(first);
            LayoutParams under = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            under.leftMargin = look.dp(Look.MARGIN);
            addView(detail, under);
        }

        void show(String mark, String label, String more, int color) {
            Look.say(letter, mark);
            Look.say(name, label);
            if (color != colour) name.setTextColor(look.touchable(color));
            colour = color;
            Look.say(detail, more);
            detail.setVisibility(more.isEmpty() ? GONE : VISIBLE);
        }
    }
}

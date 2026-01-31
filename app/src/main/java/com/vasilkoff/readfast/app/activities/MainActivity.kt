package com.vasilkoff.readfast.app.activities

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Parcelable
import android.preference.PreferenceManager
import android.util.Log
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.view.MenuItemCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.FragmentTransaction
import com.github.axet.androidlibrary.app.FileTypeDetector.DownloadInterrupted
import com.github.axet.androidlibrary.preferences.RotatePreferenceCompat
import com.github.axet.androidlibrary.widgets.CacheImagesAdapter
import com.github.axet.androidlibrary.widgets.ErrorDialog
import com.github.axet.androidlibrary.widgets.OpenChoicer
import com.github.axet.androidlibrary.widgets.OpenFileDialog
import com.github.axet.androidlibrary.widgets.SearchView
import com.github.axet.androidlibrary.widgets.ThemeUtils
import com.github.axet.androidlibrary.widgets.WebViewCustom
import com.google.android.material.internal.NavigationMenuItemView
import com.google.android.material.navigation.NavigationView
import com.vasilkoff.readfast.R
import com.vasilkoff.readfast.app.BookApplication
import com.vasilkoff.readfast.app.Storage
import com.vasilkoff.readfast.app.Storage.Progress
import com.vasilkoff.readfast.app.Storage.RecentInfo
import com.vasilkoff.readfast.fragments.LibraryFragment
import com.vasilkoff.readfast.fragments.LibraryFragment.Companion.newInstance
import com.vasilkoff.readfast.fragments.ReaderFragment
import com.vasilkoff.readfast.fragments.ReaderFragment.Companion.newInstance
import com.vasilkoff.readfast.widgets.FBReaderView
import com.vasilkoff.readfast.widgets.FBReaderView.ZLTextIndexPosition
import org.geometerplus.fbreader.fbreader.options.ImageOptions
import org.geometerplus.fbreader.fbreader.options.MiscOptions
import org.geometerplus.zlibrary.text.view.ZLTextPosition
import java.util.Collections

class MainActivity : FullscreenActivity(), NavigationView.OnNavigationItemSelectedListener,
    OnSharedPreferenceChangeListener {
    var storage: Storage? = null
    var isRunning = false
    var choicer: OpenChoicer? = null
    var lastSearch: String? = null
    var libraryFragment = newInstance()
    var volumeEnabled = true // tmp enabled / disable volume keys
    var receiver: BroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == FBReaderView.ACTION_MENU) toggle()
        }
    }

    interface SearchListener {
        val hint: String?
        fun search(s: String?)
        fun searchClose()
    }

    interface OnBackPressed {
        fun onBackPressed(): Boolean
    }

    class SortByPage : Comparator<RecentInfo> {
        override fun compare(o1: RecentInfo, o2: RecentInfo): Int {
            val r =
                Integer.valueOf(o1.position.paragraphIndex).compareTo(o2.position.paragraphIndex)
            return if (r != 0) r else Integer.valueOf(o1.position.elementIndex)
                .compareTo(o2.position.elementIndex)
        }
    }

    class ResourcesMap(context: Context, k: Int, v: Int) : HashMap<String?, String?>() {
        init {
            val kk = context.resources.getStringArray(k)
            val vv = context.resources.getStringArray(v)
            for (i in kk.indices) put(kk[i], vv[i])
        }
    }

    class ProgressDialog(context: Context?) : AlertDialog.Builder(
        context!!
    ) {
        var handler = Handler()
        var load: ProgressBar
        var v: ProgressBar
        var text: TextView
        var dialog: AlertDialog? = null
        var progress: Progress = object : Progress() {
            override fun progress(bytes: Long, total: Long) {
                handler.post { this@ProgressDialog.progress(bytes, total) }
            }
        }

        init {
            val dp10 = ThemeUtils.dp2px(context, 10f)
            val ll = LinearLayout(context)
            ll.orientation = LinearLayout.VERTICAL
            v = ProgressBar(context)
            v.isIndeterminate = true
            v.setPadding(dp10, dp10, dp10, dp10)
            ll.addView(v)
            load = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal)
            load.setPadding(dp10, dp10, dp10, dp10)
            load.max = 100
            ll.addView(load)
            text = TextView(context)
            text.setPadding(dp10, dp10, dp10, dp10)
            ll.addView(text)
            load.visibility = View.GONE
            text.visibility = View.GONE
            setTitle(R.string.loading_book)
            setView(ll)
            setCancelable(false)
            setPositiveButton(android.R.string.cancel) { dialog, which -> }
        }

        fun progress(bytes: Long, total: Long) {
            var str = BookApplication.formatSize(context, bytes)
            if (total > 0) {
                str += " / " + BookApplication.formatSize(context, total)
                load.progress = (bytes * 100 / total).toInt()
                load.visibility = View.VISIBLE
                v.visibility = View.GONE
            } else {
                load.visibility = View.GONE
                v.visibility = View.VISIBLE
            }
            str += String.format(
                " (%s%s)",
                BookApplication.formatSize(context, progress.info.currentSpeed.toLong()),
                context.getString(R.string.per_second)
            )
            text.text = str
            text.visibility = View.VISIBLE
        }

        fun build() {
            dialog = super.create()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        storage = Storage(this)

        // TODO: fix this registerReceiver
        //registerReceiver(receiver, new IntentFilter(FBReaderView.ACTION_MENU));
        if (savedInstanceState == null && intent.getParcelableExtra<Parcelable?>(SAVE_INSTANCE_STATE) == null) {
            openLibrary()
            openIntent(intent)
        }
        RotatePreferenceCompat.onCreate(this, BookApplication.PREFERENCE_ROTATE)
        val shared = PreferenceManager.getDefaultSharedPreferences(this)
        shared.registerOnSharedPreferenceChangeListener(this)
    }

    @SuppressLint("RestrictedApi")
    override fun onBackPressed() {
        val fm = supportFragmentManager
        val ff = fm.fragments
        if (ff != null) {
            for (f in ff) {
                if (f != null && f.isVisible && f is OnBackPressed) {
                    val s = f as OnBackPressed
                    if (s.onBackPressed()) return
                }
            }
        }
        super.onBackPressed()
        if (fm.backStackEntryCount == 0) onResume() // udpate theme if changed
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main, menu)
        val searchMenu = menu.findItem(R.id.action_search)
        val shared = PreferenceManager.getDefaultSharedPreferences(this)
        val theme = menu.findItem(R.id.action_theme)
        val t = shared.getString(BookApplication.PREFERENCE_THEME, "")
        //        if (t.equals(getString(R.string.Theme_System))) {
//            theme.setVisible(false);
//        } else {
//            theme.setVisible(true);
//            String d = getString(R.string.Theme_Dark);
//            theme.setIcon(t.equals(d) ? R.drawable.ic_brightness_night_white_24dp : R.drawable.ic_brightness_day_white_24dp);
//            ResourcesMap map = new ResourcesMap(this, R.array.themes_values, R.array.themes_text);
//            theme.setTitle(map.get(getString(t.equals(d) ? R.string.Theme_Dark : R.string.Theme_Light)));
//        }
        val searchView = MenuItemCompat.getActionView(searchMenu) as SearchView
        searchView.setOnQueryTextListener(object :
            androidx.appcompat.widget.SearchView.OnQueryTextListener {
            @SuppressLint("RestrictedApi")
            override fun onQueryTextSubmit(query: String): Boolean {
                lastSearch = query
                searchView.clearFocus()
                val fm = supportFragmentManager
                for (f in fm.fragments) {
                    if (f != null && f.isVisible && f is SearchListener) {
                        val s = f as SearchListener
                        s.search(searchView.query.toString())
                    }
                }
                return true
            }

            override fun onQueryTextChange(newText: String): Boolean {
                return false
            }
        })
        searchView.setOnSearchClickListener {
            if (lastSearch != null && !lastSearch!!.isEmpty()) searchView.setQuery(
                lastSearch,
                false
            )
            val fm = supportFragmentManager
            for (f in fm.fragments) {
                if (f != null && f.isVisible && f is SearchListener) {
                    val s = f as SearchListener
                    searchView.queryHint = s.hint
                }
            }
        }
        searchView.setOnCollapsedListener {
            val fm = supportFragmentManager
            for (f in fm.fragments) {
                if (f != null && f.isVisible && f is SearchListener) {
                    val s = f as SearchListener
                    s.searchClose()
                }
            }
        }
        searchView.setOnCloseButtonListener { lastSearch = "" }
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        val id = item.itemId
//        if (id == R.id.action_about) {
//            AboutPreferenceCompat.buildDialog(this, R.raw.about).show()
//            return true
//        }
//        if (id == R.id.action_settings) {
//            SettingsActivity.startActivity(this)
//            return true
//        }
//        val shared = PreferenceManager.getDefaultSharedPreferences(this)
//        if (id == R.id.action_file) {
//            val last = shared.getString(BookApplication.PREFERENCE_LAST_PATH, null)
//            var old: Uri? = null
//            if (last != null) {
//                old = Uri.parse(last)
//                var f = Storage.getFile(old)
//                while (f != null && !f.exists()) f = f.parentFile
//                if (f != null) old = Uri.fromFile(f)
//            } else {
//                old = Uri.parse(ContentResolver.SCHEME_CONTENT + Storage.CSS) // show SAF default
//            }
//            choicer = object : OpenChoicer(OpenFileDialog.DIALOG_TYPE.FILE_DIALOG, true) {
//                override fun onResult(uri: Uri) {
//                    val s = uri.scheme
//                    if (s == ContentResolver.SCHEME_FILE) {
//                        var f = Storage.getFile(uri)
//                        f = f.parentFile
//                        val editor = shared.edit()
//                        editor.putString(BookApplication.PREFERENCE_LAST_PATH, f.toString())
//                        editor.commit()
//                    }
//                    loadBook(uri, null)
//                }
//            }
//            choicer.setStorageAccessFramework(this, RESULT_FILE)
//            choicer.setPermissionsDialog(this, Storage.PERMISSIONS_RO, RESULT_FILE)
//            choicer.show(old)
//        }
        return if (id == R.id.action_theme) {
//            SharedPreferences.Editor edit = shared.edit();
//            String t = shared.getString(BookApplication.PREFERENCE_THEME, "");
//            String d = getString(R.string.Theme_Dark);
//            edit.putString(BookApplication.PREFERENCE_THEME, t.equals(d) ? getString(R.string.Theme_Light) : d);
//            edit.commit();
//            restartActivity();
            true
        } else super.onOptionsItemSelected(item)
    }

    override fun onNavigationItemSelected(item: MenuItem): Boolean {
        val id = item.itemId
        if (id == R.id.nav_library) openLibrary()
        return true
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openIntent(intent)
    }

    fun openIntent(intent: Intent?) {
        if (intent == null) return
        val a = intent.action ?: return
        var u = intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
        if (u == null) u = intent.data
        if (u == null) {
            val t = intent.getStringExtra(Intent.EXTRA_TEXT) // handling SEND intents
            if (t != null && t.startsWith(WebViewCustom.SCHEME_HTTP)) u = Uri.parse(t)
        }
        if (u == null) return
        loadBook(u, null)
    }

    fun loadBook(u: Uri?, success: Runnable?) {
        val builder = ProgressDialog(this)
        val d = builder.create()
        d.show()
        val thread: Thread = object : Thread("load book") {
            override fun run() {
                val t = currentThread()
                //                d.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
//                    @Override
//                    public void onClick(View v) {
//                        t.interrupt();
//                    }
//                });
                try {
                    val book = storage!!.load(u, builder.progress)
                    runOnUiThread(Runnable {
                        if (isFinishing || !isRunning) return@Runnable
                        loadBook(book)
                        success?.run()
                    })
                } catch (e: DownloadInterrupted) {
                    Log.d(TAG, "interrupted", e)
                } catch (e: Throwable) {
                    ErrorDialog.Post(this@MainActivity, e)
                } finally {
                    runOnUiThread { d.cancel() }
                }
            }
        }
        thread.start()
    }

    @SuppressLint("RestrictedApi")
    fun loadBook(book: Storage.Book) {
        val uu = storage!!.recentUris(book)
        if (uu.size > 1) {
            val inflater = LayoutInflater.from(this)
            val builder = AlertDialog.Builder(this)
            val selected = ArrayList<ZLTextPosition>()
            selected.clear()
            selected.add(book.info.position)
            val fbook = storage!!.read(book)
            val done = Runnable {
                fbook.close()
                for (u in uu) {
                    try {
                        val info = RecentInfo(this@MainActivity, u)
                        book.info.merge(info)
                    } catch (e: Exception) {
                        Log.d(TAG, "unable to merge info", e)
                    }
                    Storage.delete(this@MainActivity, u)
                }
                book.info.position = selected[0]
                storage!!.save(book)
                openBook(book.url)
            }
            builder.setTitle(R.string.sync_conflict)
            val v = inflater.inflate(R.layout.recent, null)
            val r = v.findViewById<View>(R.id.recent_fbview) as FBReaderView
            // r.config.setValue(r.app.ViewOptions.ScrollbarType, 0);
            r.config.setValue(
                r.app.MiscOptions.WordTappingAction,
                MiscOptions.WordTappingActionEnum.doNothing
            )
            r.config.setValue(r.app.ImageOptions.TapAction, ImageOptions.TapActionEnum.doNothing)
            val shared = PreferenceManager.getDefaultSharedPreferences(this)
            val mode = shared.getString(BookApplication.PREFERENCE_VIEW_MODE, "")
            r.setWidget(if (mode == FBReaderView.Widgets.CONTINUOUS.toString()) FBReaderView.Widgets.CONTINUOUS else FBReaderView.Widgets.PAGING)
            r.loadBook(fbook)
            val pages = v.findViewById<View>(R.id.recent_pages) as LinearLayout
            val rr: MutableList<RecentInfo> = ArrayList()
            for (u in uu) {
                try {
                    val info = RecentInfo(this@MainActivity, u)
                    if (info.position != null) {
                        var found = false
                        for (i in rr.indices) {
                            val ii = rr[i]
                            if (ii.position.paragraphIndex == info.position.paragraphIndex && ii.position.elementIndex == info.position.elementIndex) found =
                                true
                        }
                        if (!found) {
                            rr.add(info)
                        }
                    }
                } catch (e: Exception) {
                    Log.d(TAG, "Unable to read info", e)
                }
            }
            Collections.sort(rr, SortByPage())
            if (rr.size == 1) {
                done.run()
                return
            }
            for (i in rr.indices) {
                val info = rr[i]
                val p = inflater.inflate(R.layout.recent_item, pages, false) as TextView
                if (info.position != null) p.text =
                    info.position.paragraphIndex.toString() + "." + info.position.elementIndex
                //                p.setOnClickListener(new View.OnClickListener() {
//                    @Override
//                    public void onClick(View v) {
//                        r.gotoPosition(info.position);
//                        selected.clear();
//                        selected.add(info.position);
//                    }
//                });
                pages.addView(p)
            }
            builder.setView(v)
            builder.setOnDismissListener { fbook.close() }
            builder.setNegativeButton(android.R.string.cancel) { dialog, which -> }
            builder.setPositiveButton(android.R.string.ok) { dialog, which -> done.run() }
            builder.show()
            return
        }
        openBook(book.url)
    }

    @SuppressLint("RestrictedApi")
    fun popBackStack(tag: String?, flags: Int) { // only pop existing TAG
        val fm = supportFragmentManager
        if (tag == null) {
            fm.popBackStack(null, flags)
            return
        }
        for (i in 0 until fm.backStackEntryCount) {
            val n = fm.getBackStackEntryAt(i).name
            if (n != null && n == tag) {
                fm.popBackStack(tag, flags)
                return
            }
        }
    }

    @get:SuppressLint("RestrictedApi")
    val currentFragment: Fragment?
        get() {
            val fm = supportFragmentManager
            val ff = fm.fragments
            for (f in ff) {
                if (f != null && f.isVisible) return f
            }
            return null
        }

    fun openBook(uri: Uri?) {
        popBackStack(ReaderFragment.TAG, FragmentManager.POP_BACK_STACK_INCLUSIVE)
        addFragment(newInstance(uri), ReaderFragment.TAG).commit()
    }

    fun openBook(uri: Uri?, pos: ZLTextIndexPosition?) {
        popBackStack(ReaderFragment.TAG, FragmentManager.POP_BACK_STACK_INCLUSIVE)
        addFragment(newInstance(uri, pos), ReaderFragment.TAG).commit()
    }

    fun openLibrary() {
        val fm = supportFragmentManager
        popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
        openFragment(libraryFragment, LibraryFragment.TAG).commit()
        onResume() // update theme if changed
    }

    fun addFragment(f: Fragment?, tag: String?): FragmentTransaction {
        return openFragment(f, tag).addToBackStack(tag)
    }

    fun openFragment(f: Fragment?, tag: String?): FragmentTransaction {
        val fm = supportFragmentManager
        return fm.beginTransaction().replace(R.id.main_content, f!!, tag)
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(receiver)
        RotatePreferenceCompat.onDestroy(this)
        val shared = PreferenceManager.getDefaultSharedPreferences(this)
        shared.unregisterOnSharedPreferenceChangeListener(this)
    }

    override fun onPause() {
        super.onPause()
        isRunning = false
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            RESULT_FILE, RESULT_ADD_CATALOG -> if (choicer != null) // called twice or activity reacated
                choicer!!.onRequestPermissionsResult(permissions, grantResults)
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        when (requestCode) {
            RESULT_FILE, RESULT_ADD_CATALOG -> if (choicer != null) // called twice or activity reacated
                choicer!!.onActivityResult(resultCode, data)
        }
    }

    @SuppressLint("RestrictedApi")
    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val shared = PreferenceManager.getDefaultSharedPreferences(this)
        if (volumeEnabled && shared.getBoolean(BookApplication.PREFERENCE_VOLUME_KEYS, false)) {
            val fm = supportFragmentManager
            for (f in fm.fragments) {
                if (f != null && f.isVisible && f is ReaderFragment) {
                    if (f.onKeyDown(keyCode, event)) return true
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    @SuppressLint("RestrictedApi")
    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        val shared = PreferenceManager.getDefaultSharedPreferences(this)
        if (volumeEnabled && shared.getBoolean(BookApplication.PREFERENCE_VOLUME_KEYS, false)) {
            val fm = supportFragmentManager
            for (f in fm.fragments) {
                if (f != null && f.isVisible && f is ReaderFragment) {
                    if (f.onKeyUp(keyCode, event)) return true
                }
            }
        }
        return super.onKeyUp(keyCode, event)
    }

    override fun onResume() {
        super.onResume()
        isRunning = true
        RotatePreferenceCompat.onResume(this, BookApplication.PREFERENCE_ROTATE)
        CacheImagesAdapter.cacheClear(this)
        BookApplication.from(this).ttf.preloadFonts()
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences, key: String?) {
        if (key == BookApplication.PREFERENCE_THEME) invalidateOptionsMenu()
    }

    companion object {
        val TAG = MainActivity::class.java.simpleName
        const val RESULT_FILE = 1
        const val RESULT_ADD_CATALOG = 2
        @SuppressLint("RestrictedApi")
        fun findView(p: ViewGroup, item: MenuItem): View? {
            for (i in 0 until p.childCount) {
                val v = p.getChildAt(i)
                if (v is ViewGroup) {
                    val m = findView(v, item)
                    if (m != null) return m
                }
                if (v is NavigationMenuItemView) {
                    if (v.itemData == item) return v
                }
                if (v.id == item.itemId) return v
            }
            return null
        }
    }
}

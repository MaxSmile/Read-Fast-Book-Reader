package com.vasilkoff.readfast.app

import android.annotation.TargetApi
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.SparseArray
import com.github.axet.androidlibrary.app.Natives
import com.github.axet.androidlibrary.widgets.CacheImagesAdapter
import com.github.axet.pdfium.Config
import com.github.axet.pdfium.Pdfium
import com.vasilkoff.readfast.app.PDFPlugin.Selection
import com.vasilkoff.readfast.app.Storage.FBook
import com.vasilkoff.readfast.widgets.FBReaderView
import com.vasilkoff.readfast.widgets.ScrollWidget.ScrollAdapter.PageCursor
import org.geometerplus.fbreader.book.AbstractBook
import org.geometerplus.fbreader.book.BookUtil
import org.geometerplus.fbreader.bookmodel.BookModel
import org.geometerplus.fbreader.bookmodel.TOCTree
import org.geometerplus.fbreader.formats.BookReadingException
import org.geometerplus.fbreader.formats.BuiltinFormatPlugin
import org.geometerplus.zlibrary.core.encodings.EncodingCollection
import org.geometerplus.zlibrary.core.filesystem.ZLFile
import org.geometerplus.zlibrary.core.image.ZLImage
import org.geometerplus.zlibrary.core.view.ZLViewEnums.PageIndex
import org.geometerplus.zlibrary.text.model.ZLTextMark
import org.geometerplus.zlibrary.text.model.ZLTextModel
import org.geometerplus.zlibrary.text.model.ZLTextParagraph
import org.geometerplus.zlibrary.text.view.ZLTextFixedPosition
import org.geometerplus.zlibrary.text.view.ZLTextPosition
import org.geometerplus.zlibrary.ui.android.image.ZLBitmapImage
import java.io.File
import java.io.IOException
import java.text.Normalizer
import java.util.Arrays

class PDFPlugin(info: Storage.Info?) : BuiltinFormatPlugin(info, EXT), Plugin {
    class UL : Comparator<Rect> {
        override fun compare(o1: Rect, o2: Rect): Int {
            val r = Integer.valueOf(o2.top).compareTo(Integer.valueOf(o1.top))
            return if (r != 0) r else Integer.valueOf(o1.left)
                .compareTo(Integer.valueOf(o2.left))
        }
    }

    class SelectionPage {
        var page: Int
        var ppage: Pdfium.Page
        var text: Pdfium.Text
        var index // char index
                : Int
        var count // total symbols
                : Int
        var w: Int
        var h: Int
        var sorted: Array<Rect>

        constructor(s: SelectionPage) {
            page = s.page
            ppage = s.ppage
            text = s.text
            index = s.index
            count = s.count
            w = s.w
            h = s.h
            sorted = s.sorted
        }

        constructor(pdfium: Pdfium?, page: Plugin.View.Selection.Page) : this(
            page.page,
            pdfium!!.openPage(page.page),
            page.w,
            page.h
        )

        constructor(pdfium: Pdfium?, page: Int) : this(page, pdfium!!.openPage(page), 0, 0)
        constructor(p: Int, page: Pdfium.Page, w: Int, h: Int) {
            this.page = p
            ppage = page
            text = page.open()
            count = text.count
            this.w = w
            this.h = h
            index = -1
            sorted = text.getBounds(0, count)
            Arrays.sort(sorted, UL())
        }

        fun first(): Int {
            for (r in sorted) {
                val k = Rect(r)
                var index: Int
                do {
                    index = text.getIndex(k.left, k.centerY())
                } while (index == -1 && ++k.left < k.right)
                if (index != -1) return index
            }
            return 0
        }

        fun close() {
            text.close()
            ppage.close()
        }
    }

    class Selection : Plugin.View.Selection {
        var pdfium: Pdfium?
        var start: SelectionPage? = null
        var end: SelectionPage? = null
        var map = SparseArray<SelectionPage>()

        inner class SelectionBounds() {
            var page: SelectionPage? = null // current
            var s: SelectionPage? = null
            var e: SelectionPage? = null
            var ss = 0 // start index
            var ll // last index
                    : Int
            var ee = 0 // end index
            var cc = 0 // count
            var first = false
            var last = false
            var reverse = false

            constructor(p: Page) : this(p.page) {
                start!!.w = p.w
                start!!.h = p.h
                end!!.w = p.w
                end!!.h = p.h
                page!!.w = p.w // page can be opened by open
                page!!.h = p.h
            }

            constructor(p: Int) : this() {
                if (s!!.page == e!!.page) {
                    page = s
                    ss = s!!.index
                    ee = e!!.index + 1
                    cc = ee - ss
                    first = true
                    last = true
                    if (reverse) ss++
                } else if (s!!.page == p) {
                    page = s
                    ss = s!!.index
                    ee = s!!.count
                    cc = ee - ss
                    first = true
                    last = false
                    if (reverse) ss++
                } else if (e!!.page == p) {
                    page = e
                    ss = e!!.first()
                    ee = e!!.index + 1
                    cc = ee - ss
                    first = false
                    last = true
                } else {
                    page = open(p)
                    ss = page!!.first()
                    ee = page!!.count
                    cc = ee - ss
                    first = false
                    last = false
                }
                ll = ee - 1
            }

            init {
                if (start!!.page > end!!.page) {
                    reverse = true
                    s = end
                    e = start
                } else {
                    if (start!!.page == end!!.page) {
                        if (start!!.index > end!!.index) {
                            reverse = true
                            s = end
                            e = start
                        } else {
                            s = start
                            e = end
                        }
                    } else {
                        s = start
                        e = end
                    }
                }
            }
        }

        constructor(pdfium: Pdfium?, page: SelectionPage, point: Point) {
            var point = point
            this.pdfium = pdfium
            map.put(page.page, page)
            point = Point(page.ppage.toPage(0, 0, page.w, page.h, 0, point.x, point.y))
            selectWord(page, point)
        }

        constructor(pdfium: Pdfium?, start: ZLTextPosition, end: ZLTextPosition) {
            this.pdfium = pdfium
            this.start = open(start.paragraphIndex)
            this.start!!.index = start.elementIndex
            this.end = open(end.paragraphIndex)
            this.end!!.index = end.elementIndex
        }

        constructor(pdfium: Pdfium?, page: Int) {
            this.pdfium = pdfium
            start = open(page)
            start!!.index = 0
            end = open(page)
            end!!.index = end!!.count
        }

        val isEmpty: Boolean
            get() = if (start == null || end == null) true else start!!.index == -1 || end!!.index == -1

        fun isWord(p: SelectionPage?, i: Int): Boolean {
            var s = p!!.text.getText(i, 1)
            if (s == null || s.length != 1) return false
            s = Normalizer.normalize(s, Normalizer.Form.NFC)
                .lowercase() // й composed as two chars sometimes.
            s = Normalizer.normalize(s, Normalizer.Form.NFC).lowercase()
            return isWord(s.toCharArray()[0])
        }

        fun open(page: Page): SelectionPage {
            var p = map[page.page]
            if (p != null) {
                p.w = page.w
                p.h = page.h
            }
            if (p == null) {
                p = SelectionPage(pdfium, page)
                map.put(p.page, p)
            }
            return SelectionPage(p)
        }

        fun open(page: Int): SelectionPage {
            var p = map[page]
            if (p == null) {
                p = SelectionPage(pdfium, page)
                map.put(p.page, p)
            }
            return SelectionPage(p)
        }

        fun selectWord(page: SelectionPage, point: Point) {
            start = page
            val index = start!!.text.getIndex(point.x, point.y)
            if (index < 0 || index >= start!!.count) return
            var start = index
            while (start >= 0 && isWord(this.start, start)) {
                this.start!!.index = start
                start--
            }
            end = SelectionPage(page)
            var end = index
            while (end < this.end!!.count && isWord(this.end, end)) {
                this.end!!.index = end
                end++
            }
        }

        override fun setStart(page: Page, point: Point) {
            var point = point
            val start = open(page)
            if (start.count > 0) {
                point = Point(start.ppage.toPage(0, 0, page.w, page.h, 0, point.x, point.y))
                val index = start.text.getIndex(point.x, point.y)
                if (index == -1) return
                start.index = index
                this.start = start
            }
        }

        override fun setEnd(page: Page, point: Point) {
            var point = point
            val end = open(page)
            if (end.count > 0) {
                point = Point(end.ppage.toPage(0, 0, page.w, page.h, 0, point.x, point.y))
                val index = end.text.getIndex(point.x, point.y)
                if (index == -1) return
                end.index = index
                this.end = end
            }
        }

        override fun getText(): String {
            val b: SelectionBounds = SelectionBounds()
            val text = StringBuilder()
            for (i in b.s!!.page..b.e!!.page) text.append(getText(i))
            return text.toString()
        }

        fun getText(i: Int): String {
            val b: SelectionBounds = SelectionBounds(i)
            return b.page!!.text.getText(b.ss, b.cc)
        }

        override fun getBoundsAll(page: Page): Array<Rect> {
            val p = open(page)
            val rr = p.text.getBounds(0, p.count)
            for (i in rr.indices) {
                var r = rr[i]
                r = p.ppage.toDevice(0, 0, p.w, p.h, 0, r)
                rr[i] = r
            }
            return rr
        }

        override fun getBounds(p: Page): Bounds {
            val bounds = Bounds()
            val b: SelectionBounds = SelectionBounds(p)
            bounds.reverse = b.reverse
            bounds.start = b.first
            bounds.end = b.last
            bounds.rr = b.page!!.text.getBounds(b.ss, b.cc)
            for (i in bounds.rr.indices) {
                var r = bounds.rr[i]
                r = b.page!!.ppage.toDevice(0, 0, b.page!!.w, b.page!!.h, 0, r)
                bounds.rr[i] = r
            }
            return bounds
        }

        override fun inBetween(page: Page, start: Point, end: Point): Boolean {
            val b: SelectionBounds = SelectionBounds(page)
            if (b.s!!.page < page.page && page.page < b.e!!.page) return true
            if (b.page!!.count > 0) {
                val p1 = Point(
                    b.page!!.ppage.toPage(0, 0, page.w, page.h, 0, start.x, start.y)
                )
                val i1 = b.page!!.text.getIndex(p1.x, p1.y)
                if (i1 == -1) return null
                val p2 = Point(
                    b.page!!.ppage.toPage(0, 0, page.w, page.h, 0, end.x, end.y)
                )
                val i2 = b.page!!.text.getIndex(p2.x, p2.y)
                if (i2 == -1) return null
                return if (i2 < i1) null else i1 <= b.ss && b.ss <= i2 || i1 <= b.ll && b.ll <= i2 // document incorrectly marked (last symbol appears at the end of page)
            }
            return null
        }

        override fun isValid(page: Page, point: Point): Boolean {
            var point = point
            val b: SelectionBounds = SelectionBounds(page)
            if (b.page!!.count > 0) {
                point = Point(b.page!!.ppage.toPage(0, 0, page.w, page.h, 0, point.x, point.y))
                val index = b.page!!.text.getIndex(point.x, point.y)
                return index != -1
            }
            return false
        }

        override fun isSelected(page: Int): Boolean {
            val b: SelectionBounds = SelectionBounds(page)
            return b.s!!.page <= page && page <= b.e!!.page
        }

        override fun isAbove(page: Page, point: Point): Boolean {
            var point = point
            val b: SelectionBounds = SelectionBounds(page)
            if (b.s!!.page < page.page) return true
            if (b.page!!.count > 0) {
                point = Point(b.page!!.ppage.toPage(0, 0, page.w, page.h, 0, point.x, point.y))
                val index = b.page!!.text.getIndex(point.x, point.y)
                return if (index == -1) null else b.ss < index || b.ll < index
            }
            return null
        }

        override fun isBelow(page: Page, point: Point): Boolean {
            var point = point
            val b: SelectionBounds = SelectionBounds(page)
            if (b.e!!.page > page.page) return true
            if (b.page!!.count > 0) {
                point = Point(b.page!!.ppage.toPage(0, 0, page.w, page.h, 0, point.x, point.y))
                val index = b.page!!.text.getIndex(point.x, point.y)
                return if (index == -1) null else index < b.ss || index < b.ll
            }
            return null
        }

        override fun close() {
            if (start != null) {
                start!!.close()
                start = null
            }
            if (end != null) {
                end!!.close()
                end = null
            }
            for (i in 0 until map.size()) {
                val page = map.valueAt(i)
                page.close()
            }
            map.clear()
        }

        override fun getStart(): ZLTextFixedPosition {
            return ZLTextFixedPosition(start!!.page, start!!.index, 0)
        }

        override fun getEnd(): ZLTextFixedPosition {
            return ZLTextFixedPosition(end!!.page, end!!.index, 0)
        }
    }

    class SearchResult(var page: Int, var start: Int, c: Int) {
        var end: Int

        init {
            end = start + c
        }

        fun count(): Int {
            return end - start
        }
    }

    class PdfSearch(var pdfium: Pdfium?, var str: String?) : Plugin.View.Search() {
        var all = ArrayList<SearchResult>()
        var pages = SparseArray<ArrayList<SearchResult>>()
        var index: Int
        var page // inital page to show
                : Int

        init {
            index = -1
            page = -1
        }

        fun hasText(page: Int): Boolean {
            val p = pdfium!!.openPage(page) ?: return false
            val t = p.open()
            return try {
                t != null && t.count > 0
            } finally {
                t?.close()
                p.close()
            }
        }

        fun search(i: Int): ArrayList<SearchResult> {
            val page = pdfium!!.openPage(i)
            val text = page.open()
            val pattern = str!!.lowercase()
            val rr = ArrayList<SearchResult>()
            if (text.count > 0) {
                var str = text.getText(0, text.count)
                str = str.lowercase()
                var index = str.indexOf(pattern)
                while (index != -1) {
                    val ss = SearchResult(i, index, pattern.length)
                    rr.add(ss)
                    index = str.indexOf(pattern, index + 1)
                }
            }
            pages.put(i, rr)
            text.close()
            page.close()
            return rr
        }

        override fun getBounds(page: Plugin.View.Selection.Page): Bounds {
            val bounds = Bounds()
            val list = pages[page.page] ?: return null
            val p = pdfium!!.openPage(page.page)
            val t = p.open()
            val rr = ArrayList<Rect>()
            for (i in list.indices) {
                val r = list[i]
                val hh = ArrayList<Rect>()
                val bb = t.getBounds(r.start, r.count())
                for (b in bb) {
                    b = p.toDevice(0, 0, page.w, page.h, 0, b)
                    rr.add(b)
                    hh.add(b)
                }
                if (index >= 0 && r === all[index]) {
                    bounds.highlight = hh.toTypedArray<Rect>()
                }
            }
            bounds.rr = rr.toTypedArray<Rect>()
            t.close()
            p.close()
            return bounds
        }

        override fun getCount(): Int {
            return all.size
        }

        override fun next(): Int {
            if (all.size == 0) return -1
            if (index == -1 && page != -1) {
                for (i in all.indices) {
                    if (all[i].page >= page) {
                        index = i
                        return all[i].page
                    }
                }
            }
            index++
            if (index >= all.size) {
                for (i in all[index - 1].page + 1 until pdfium!!.pagesCount) {
                    all.addAll(search(i))
                    if (index < all.size) return all[index].page
                }
                index = all.size - 1
            }
            return all[index].page
        }

        override fun prev(): Int {
            if (all.size == 0) return -1
            if (index == -1 && page != -1) {
                var i = all.size - 1
                while (i >= 0) {
                    if (all[i].page <= page) {
                        while (i >= 0 && all[i].page == page) {
                            index = i
                            i--
                        }
                        return all[index].page
                    }
                    i--
                }
            }
            index--
            if (index < 0) {
                val r = all[0]
                for (i in r.page - 1 downTo 1) {
                    all.addAll(0, search(i))
                    index = all.indexOf(r) - 1
                    if (index >= 0) return all[index].page
                }
                index = 0
            }
            return all[index].page
        }

        override fun setPage(page: Int) {
            this.page = page
            if (str == null || str!!.isEmpty()) return
            for (i in 0 until pdfium!!.pagesCount) {
                all.addAll(search(Plugin.View.Selection.odd(page, i, pdfium!!.pagesCount)))
                if (all.size > 0) return
            }
        }

        override fun close() {}
    }

    @TargetApi(21)
    class NativePage : Plugin.Page {
        var doc: PdfRenderer
        var page: PdfRenderer.Page? = null

        constructor(r: NativePage) : super(r) {
            doc = r.doc
        }

        constructor(r: NativePage, index: PageIndex, w: Int, h: Int) : this(r) {
            this.w = w
            this.h = h
            load(index)
            if (index == PageIndex.current) {
                load()
                renderPage()
            }
        }

        constructor(d: PdfRenderer) {
            doc = d
        }

        override fun getPagesCount(): Int {
            return doc.pageCount
        }

        override fun load() {
            if (page != null) page!!.close()
            page = doc.openPage(pageNumber)
            pageBox = Plugin.Box(0, 0, page.getWidth(), page.getHeight())
        }
    }

    @TargetApi(21)
    class NativeView(f: ZLFile) : Plugin.View() {
        var doc: PdfRenderer? = null

        init {
            try {
                val fd =
                    ParcelFileDescriptor.open(File(f.path), ParcelFileDescriptor.MODE_READ_ONLY)
                doc = PdfRenderer(fd)
                current = NativePage(doc!!)
            } catch (e: IOException) {
                throw RuntimeException(e)
            }
        }

        override fun close() {
            doc!!.close()
        }

        override fun draw(canvas: Canvas, w: Int, h: Int, index: PageIndex, c: Bitmap.Config) {
            val r = NativePage(current as NativePage, index, w, h)
            if (index == PageIndex.current) current.updatePage(r)
            r.scale(w, h)
            val render = r.renderRect()
            val bm = Bitmap.createBitmap(r.pageBox.w, r.pageBox.h, c)
            bm.eraseColor(FBReaderView.PAGE_PAPER_COLOR)
            r.page!!.render(bm, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            canvas.drawBitmap(bm, render.toRect(bm.width, bm.height), render.dst, paint)
            bm.recycle()
            r.page!!.close()
            r.page = null
        }
    }

    class PdfiumPage : Plugin.Page {
        var doc: Pdfium?

        constructor(r: PdfiumPage) : super(r) {
            doc = r.doc
        }

        constructor(r: PdfiumPage, index: PageIndex, w: Int, h: Int) : this(r) {
            this.w = w
            this.h = h
            load(index)
            if (index == PageIndex.current) {
                load()
                renderPage()
            }
        }

        constructor(d: Pdfium?, page: Int, w: Int, h: Int) {
            doc = d
            this.w = w
            this.h = h
            pageNumber = page
            pageOffset = 0
            load()
            renderPage()
        }

        constructor(d: Pdfium?) {
            doc = d
            load()
        }

        override fun getPagesCount(): Int {
            return doc!!.pagesCount
        }

        override fun load() {
            load(pageNumber)
        }

        fun load(index: Int) {
            val s = doc!!.getPageSize(index)
            pageBox = Plugin.Box(0, 0, s.width, s.height)
            dpi = 72 // default Pdifium resolution
        }
    }

    open class PdfiumView(f: ZLFile) : Plugin.View() {
        var fd: ParcelFileDescriptor? = null
        var doc: Pdfium? = null

        init {
            try {
                doc = Pdfium()
                fd = ParcelFileDescriptor.open(File(f.path), ParcelFileDescriptor.MODE_READ_ONLY)
                doc!!.open(fd.getFileDescriptor())
                current = PdfiumPage(doc)
            } catch (e: IOException) {
                throw RuntimeException(e)
            }
        }

        override fun close() {
            doc!!.close()
            try {
                fd!!.close()
            } catch (e: IOException) {
                throw RuntimeException(e)
            }
        }

        override fun getPageInfo(w: Int, h: Int, c: PageCursor): Plugin.Page {
            val page: Int
            page = if (c.start == null) c.end.paragraphIndex - 1 else c.start.paragraphIndex
            return PdfiumPage(doc, page, w, h)
        }

        override fun render(w: Int, h: Int, page: Int, c: Bitmap.Config): Bitmap {
            val r = PdfiumPage(doc, page, w, h)
            r.scale(w * 2, h * 2)
            val bm = Bitmap.createBitmap(r.pageBox.w, r.pageBox.h, c)
            val p = doc!!.openPage(r.pageNumber)
            p.render(bm, 0, 0, bm.width, bm.height)
            p.close()
            bm.density = r.dpi
            return bm
        }

        override fun draw(canvas: Canvas, w: Int, h: Int, index: PageIndex, c: Bitmap.Config) {
            val r = PdfiumPage(current as PdfiumPage, index, w, h)
            if (index == PageIndex.current) current.updatePage(r)
            r.scale(w, h)
            val render = r.renderRect()
            val p = doc!!.openPage(r.pageNumber)
            val bm = Bitmap.createBitmap(r.pageBox.w, r.pageBox.h, c)
            bm.eraseColor(FBReaderView.PAGE_PAPER_COLOR)
            p.render(bm, 0, 0, bm.width, bm.height)
            p.close()
            canvas.drawBitmap(bm, render.toRect(bm.width, bm.height), render.dst, paint)
            bm.recycle()
        }

        override fun select(page: Selection.Page, point: Selection.Point): Selection {
            val start = SelectionPage(doc, page)
            if (start.count > 0) {
                val s = Selection(doc, start, point)
                if (s.isEmpty) {
                    s.close()
                    return null
                }
                return s
            }
            start.close()
            return null
        }

        override fun select(start: ZLTextPosition, end: ZLTextPosition): Selection {
            val s = Selection(doc, start, end)
            if (s.isEmpty) {
                s.close()
                return null
            }
            return s
        }

        override fun select(page: Int): Selection {
            val s = Selection(doc, page)
            if (s.isEmpty) {
                s.close()
                return null
            }
            return s
        }

        override fun getLinks(page: Selection.Page): Array<Link> {
            val p = doc!!.openPage(page.page)
            val ll = p.links
            val rr = arrayOfNulls<Link>(ll.size)
            for (i in ll.indices) {
                val l = ll[i]
                rr[i] = Link(l.uri, l.index, p.toDevice(0, 0, page.w, page.h, 0, l.bounds))
            }
            return rr
        }

        override fun search(text: String): Search {
            val s = PdfSearch(doc, text)
            for (i in 0 until doc!!.pagesCount) {
                if (s.hasText(i)) return s
            }
            s.close()
            return null
        }
    }

    class PDFTextModel(f: ZLFile) : PdfiumView(f), ZLTextModel {
        @Throws(Throwable::class)
        protected fun finalize() {
            super.finalize()
            close()
        }

        override fun getId(): String {
            return null
        }

        override fun getLanguage(): String {
            return null
        }

        override fun getParagraphsNumber(): Int {
            return doc!!.pagesCount
        }

        override fun getParagraph(index: Int): ZLTextParagraph {
            return object : ZLTextParagraph {
                override fun iterator(): ZLTextParagraph.EntryIterator {
                    return null
                }

                override fun getKind(): Byte {
                    return ZLTextParagraph.Kind.END_OF_TEXT_PARAGRAPH
                }
            }
        }

        override fun removeAllMarks() {}
        override fun getFirstMark(): ZLTextMark {
            return null
        }

        override fun getLastMark(): ZLTextMark {
            return null
        }

        override fun getNextMark(position: ZLTextMark): ZLTextMark {
            return null
        }

        override fun getPreviousMark(position: ZLTextMark): ZLTextMark {
            return null
        }

        override fun getMarks(): List<ZLTextMark> {
            return ArrayList()
        }

        override fun getTextLength(index: Int): Int {
            return index // index - page
        }

        override fun findParagraphByTextLength(length: Int): Int {
            return 0
        }

        override fun search(
            text: String,
            startIndex: Int,
            endIndex: Int,
            ignoreCase: Boolean
        ): Int {
            return 0
        }
    }

    override fun create(fbook: FBook): Plugin.View {
        return PdfiumView(BookUtil.fileByBook(fbook.book))
    }

    @Throws(BookReadingException::class)
    override fun readMetainfo(book: AbstractBook) {
        val f = BookUtil.fileByBook(book)
        try {
            val doc = Pdfium()
            val fd = ParcelFileDescriptor.open(File(f.path), ParcelFileDescriptor.MODE_READ_ONLY)
            doc.open(fd.fileDescriptor)
            book.addAuthor(doc.getMeta(Pdfium.META_AUTHOR))
            book.title = doc.getMeta(Pdfium.META_TITLE)
            doc.close()
        } catch (e: IOException) {
            throw RuntimeException(e)
        }
    }

    @Throws(BookReadingException::class)
    override fun readUids(book: AbstractBook) {
    }

    @Throws(BookReadingException::class)
    override fun detectLanguageAndEncoding(book: AbstractBook) {
    }

    override fun readCover(f: ZLFile): ZLImage {
        val view = PdfiumView(f)
        view.current.scale(
            CacheImagesAdapter.COVER_SIZE,
            CacheImagesAdapter.COVER_SIZE
        ) // reduce render memory footprint
        val bm = Bitmap.createBitmap(
            view.current.pageBox.w,
            view.current.pageBox.h,
            Bitmap.Config.RGB_565
        )
        val canvas = Canvas(bm)
        view.drawWallpaper(canvas)
        view.draw(canvas, bm.width, bm.height, PageIndex.current)
        view.close()
        return ZLBitmapImage(bm)
    }

    override fun readAnnotation(file: ZLFile): String {
        return null
    }

    override fun priority(): Int {
        return 0
    }

    override fun supportedEncodings(): EncodingCollection {
        return null
    }

    @Throws(BookReadingException::class)
    override fun readModel(model: BookModel) {
        val m = PDFTextModel(BookUtil.fileByBook(model.Book))
        model.setBookTextModel(m)
        val bookmarks = m.doc!!.toc
        loadTOC(0, 0, bookmarks, model.TOCTree)
    }

    fun loadTOC(pos: Int, level: Int, bb: Array<Pdfium.Bookmark>, tree: TOCTree?): Int {
        var count = 0
        var last: TOCTree? = null
        var i = pos
        while (i < bb.size) {
            val b = bb[i]
            val tt = b.title
            if (tt == null || tt.isEmpty()) {
                continue
            }
            if (b.level > level) {
                val c = loadTOC(i, b.level, bb, last)
                i += c
                count += c
            } else if (b.level < level) {
                break
            } else {
                val t = TOCTree(tree)
                t.text = tt
                t.setReference(null, b.page)
                last = t
                i++
                count++
            }
        }
        return count
    }

    companion object {
        var TAG = PDFPlugin::class.java.simpleName
        const val EXT = "pdf"
        @JvmStatic
        fun create(info: Storage.Info): PDFPlugin {
            if (Config.natives) {
                Natives.loadLibraries(info.context, "modpdfium", "pdfiumjni")
                Config.natives = false
            }
            return PDFPlugin(info)
        }
    }
}

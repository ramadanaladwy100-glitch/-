package com.example

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.hadithpdf.HadithPdfBuilder
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class HadithPdfDeviceTest {
    private fun out(name: String) = File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null), name)

    private fun check(bookId: String, partIdx: Int, expectMinPages: Int, png: String) {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val list = runBlocking { HadithPdfBuilder.entries(ctx, bookId) }
        val part = HadithPdfBuilder.parts(bookId, list.size)[partIdx]
        val f = HadithPdfBuilder.build(ctx, list, part)
        val r = PdfRenderer(ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY))
        assertTrue("pages=${r.pageCount}", r.pageCount >= expectMinPages)
        val p = r.openPage(minOf(2, r.pageCount - 1))
        val b = Bitmap.createBitmap(840, 1190, Bitmap.Config.ARGB_8888)
        b.eraseColor(android.graphics.Color.WHITE)
        p.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        out(png).outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        p.close(); r.close()
    }

    @Test fun nawawi() = check(HadithPdfBuilder.BOOK_NAWAWI, 0, 5, "pdf-nawawi.png")
    @Test fun bukhari_first_part() = check("bukhari", 0, 50, "pdf-bukhari.png")
    @Test fun muslim_first_part() = check("muslim", 0, 50, "pdf-muslim.png")
}

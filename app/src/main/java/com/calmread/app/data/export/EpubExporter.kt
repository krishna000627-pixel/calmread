package com.calmread.app.data.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.calmread.app.domain.model.Article
import com.calmread.app.domain.model.Highlight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Generates clean, high-contrast EPUB files optimized for Kindle, Kobo, and E-Ink readers.
 * Includes optional inline Hindi translations and saved Highlights & Notes.
 */
object EpubExporter {

    suspend fun createEpubFile(
        context: Context,
        article: Article,
        includeInlineHindi: Boolean,
        highlights: List<Highlight> = emptyList()
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val exportDir = File(context.cacheDir, "epub_exports").apply { mkdirs() }
            val safeName = article.title
                .lowercase(Locale.ROOT)
                .replace(Regex("[^a-z0-9]+"), "-")
                .trim('-')
                .take(40)
                .ifBlank { "calmread-article" }
            val file = File(exportDir, "$safeName.epub")
            val bookId = "urn:uuid:${UUID.randomUUID()}"
            val dateIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(article.publishedAt))

            val bodyHtml = buildString {
                article.paragraphs.forEach { p ->
                    append("<p>${escapeXml(p.text)}</p>\n")
                    if (includeInlineHindi && !p.cachedTranslationHi.isNullOrBlank()) {
                        append("<p class=\"hi\">${escapeXml(p.cachedTranslationHi)}</p>\n")
                    }
                }
                if (highlights.isNotEmpty()) {
                    append("<hr/><h2>Highlights &amp; Notes</h2>\n")
                    highlights.forEach { h ->
                        append("<blockquote>${escapeXml(h.quoteText)}</blockquote>\n")
                        if (h.note.isNotBlank()) {
                            append("<p class=\"note\">Note: ${escapeXml(h.note)}</p>\n")
                        }
                    }
                }
            }

            val chapterXhtml = """
                <?xml version="1.0" encoding="utf-8"?>
                <!DOCTYPE html PUBLIC "-//W3C//DTD XHTML 1.1//EN" "http://www.w3.org/TR/xhtml11/DTD/xhtml11.dtd">
                <html xmlns="http://www.w3.org/1999/xhtml" xml:lang="en">
                <head>
                    <title>${escapeXml(article.title)}</title>
                    <link rel="stylesheet" type="text/css" href="style.css" />
                </head>
                <body>
                    <div class="meta">${escapeXml(article.sourceName)} &bull; ${escapeXml(dateIso)} &bull; ${article.readingMinutes} min read</div>
                    <h1>${escapeXml(article.title)}</h1>
                    <p class="subtitle">${escapeXml(article.subtitle)}</p>
                    <div class="author">By ${escapeXml(article.author)}</div>
                    <hr/>
                    $bodyHtml
                    <div class="footer">Formatted for E-Ink reading with CalmRead. Original: ${escapeXml(article.url)}</div>
                </body>
                </html>
            """.trimIndent()

            val styleCss = """
                body { font-family: Georgia, serif; line-height: 1.65; margin: 5%; color: #000000; }
                .meta { font-family: sans-serif; font-size: 0.78em; letter-spacing: 0.06em; text-transform: uppercase; color: #333333; margin-bottom: 0.6em; }
                h1 { font-size: 1.55em; line-height: 1.25; margin: 0.2em 0 0.5em 0; }
                h2 { font-size: 1.15em; margin-top: 1.2em; }
                .subtitle { font-style: italic; font-size: 1.05em; color: #222222; margin-bottom: 0.6em; }
                .author { font-family: sans-serif; font-size: 0.85em; margin-bottom: 1em; }
                hr { border: none; border-top: 1px solid #000000; margin: 1.2em 0; }
                p { margin: 0 0 1em 0; text-align: left; }
                p.hi { border-left: 2px solid #000000; padding-left: 0.8em; font-size: 0.94em; color: #222222; margin-top: -0.4em; }
                blockquote { border-left: 3px solid #000000; padding-left: 0.8em; margin: 0.8em 0; font-style: italic; }
                p.note { font-family: sans-serif; font-size: 0.85em; color: #333333; margin-top: -0.4em; }
                .footer { font-family: sans-serif; font-size: 0.72em; color: #444444; margin-top: 2em; border-top: 1px solid #999999; padding-top: 0.8em; }
            """.trimIndent()

            val containerXml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
                    <rootfiles>
                        <rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/>
                    </rootfiles>
                </container>
            """.trimIndent()

            val contentOpf = """
                <?xml version="1.0" encoding="UTF-8"?>
                <package xmlns="http://www.idpf.org/2007/opf" unique-identifier="BookId" version="2.0">
                    <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
                        <dc:title>${escapeXml(article.title)}</dc:title>
                        <dc:creator>${escapeXml(article.author)}</dc:creator>
                        <dc:publisher>${escapeXml(article.sourceName)} via CalmRead</dc:publisher>
                        <dc:language>en</dc:language>
                        <dc:date>$dateIso</dc:date>
                        <dc:identifier id="BookId">$bookId</dc:identifier>
                    </metadata>
                    <manifest>
                        <item id="ncx" href="toc.ncx" media-type="application/x-dtbncx+xml"/>
                        <item id="style" href="style.css" media-type="text/css"/>
                        <item id="chapter1" href="chapter1.xhtml" media-type="application/xhtml+xml"/>
                    </manifest>
                    <spine toc="ncx">
                        <itemref idref="chapter1"/>
                    </spine>
                </package>
            """.trimIndent()

            val tocNcx = """
                <?xml version="1.0" encoding="UTF-8"?>
                <ncx xmlns="http://www.daisy.org/z3986/2005/ncx/" version="2005-1">
                    <head>
                        <meta name="dtb:uid" content="$bookId"/>
                    </head>
                    <docTitle><text>${escapeXml(article.title)}</text></docTitle>
                    <navMap>
                        <navPoint id="navPoint-1" playOrder="1">
                            <navLabel><text>${escapeXml(article.title)}</text></navLabel>
                            <content src="chapter1.xhtml"/>
                        </navPoint>
                    </navMap>
                </ncx>
            """.trimIndent()

            ZipOutputStream(FileOutputStream(file)).use { zip ->
                val mimeBytes = "application/epub+zip".toByteArray(Charsets.US_ASCII)
                val mimeEntry = ZipEntry("mimetype").apply {
                    method = ZipEntry.STORED
                    size = mimeBytes.size.toLong()
                    compressedSize = mimeBytes.size.toLong()
                    crc = CRC32().apply { update(mimeBytes) }.value
                }
                zip.putNextEntry(mimeEntry)
                zip.write(mimeBytes)
                zip.closeEntry()

                writeEntry(zip, "META-INF/container.xml", containerXml)
                writeEntry(zip, "OEBPS/content.opf", contentOpf)
                writeEntry(zip, "OEBPS/toc.ncx", tocNcx)
                writeEntry(zip, "OEBPS/style.css", styleCss)
                writeEntry(zip, "OEBPS/chapter1.xhtml", chapterXhtml)
            }
            file
        }
    }

    fun shareEpub(context: Context, file: File, title: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/epub+zip"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "$title (EPUB)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Send EPUB to Kindle / E-Reader"))
    }

    private fun writeEntry(zip: ZipOutputStream, path: String, content: String) {
        val bytes = content.toByteArray(Charsets.UTF_8)
        zip.putNextEntry(ZipEntry(path))
        zip.write(bytes)
        zip.closeEntry()
    }

    private fun escapeXml(input: String): String =
        input.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
}

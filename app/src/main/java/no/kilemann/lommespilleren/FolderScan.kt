package no.kilemann.lommespilleren

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document

/** Leser alle lydfiler i valgt mappe og undermapper (via Androids mappevalg, ingen tillatelse til hele lagringen). */
object FolderScan {
    private const val MAX_DEPTH = 12

    fun scan(cr: ContentResolver, tree: Uri): List<Track> {
        val out = ArrayList<Track>()
        walk(cr, tree, DocumentsContract.getTreeDocumentId(tree), "", out, 0)
        return Tracks.sorted(out)
    }

    private fun walk(cr: ContentResolver, tree: Uri, docId: String, path: String, out: MutableList<Track>, depth: Int) {
        if (depth > MAX_DEPTH) return
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, docId)
        val cols = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE)
        cr.query(children, cols, null, null, null)?.use { c ->
            while (c.moveToNext()) {
                val id = c.getString(0) ?: continue
                val name = c.getString(1) ?: continue
                val mime = c.getString(2)
                if (mime == Document.MIME_TYPE_DIR) {
                    if (!name.startsWith(".")) walk(cr, tree, id, if (path.isEmpty()) name else "$path/$name", out, depth + 1)
                } else if (Tracks.isAudio(name, mime)) {
                    out.add(Track(DocumentsContract.buildDocumentUriUsingTree(tree, id).toString(), name, path))
                }
            }
        }
    }

    /** Navnet på mappa, slik brukeren kjenner den (f.eks. «Music»). */
    fun folderName(tree: Uri): String =
        DocumentsContract.getTreeDocumentId(tree).substringAfterLast(':').substringAfterLast('/').ifEmpty { "Hele lagringen" }
}

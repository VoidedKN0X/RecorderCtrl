package android.util

import java.io.File
import java.io.FileOutputStream

/** Android's own class does nothing in a unit test: this one writes `<name>.new` and renames it, as Android does. */
class AtomicFile(private val base: File) {
    private val new = File(base.path + ".new")
    fun readFully(): ByteArray = base.readBytes()
    fun startWrite(): FileOutputStream = FileOutputStream(new)
    fun finishWrite(out: FileOutputStream) { out.close(); check(new.renameTo(base)) }
    fun failWrite(out: FileOutputStream) { out.close(); new.delete() }
}

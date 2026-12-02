package ir.fattahrah.app.data

import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.zip.ZipInputStream

/**
 * JVM-only ZIP extraction logic shared by the Android importer and unit tests.
 * Every archive entry is constrained to the destination directory.
 */
internal object OfflineLibraryArchiveExtractor {
    fun extract(input: InputStream, destinationRoot: File) {
        check(destinationRoot.mkdirs() || destinationRoot.isDirectory) {
            "Library destination is unavailable"
        }
        val rootPath = destinationRoot.canonicalPath
        ZipInputStream(input).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                val archiveName = entry.name.replace('\\\\', '/')
                require(
                    !archiveName.startsWith("/") &&
                        !Regex("^[A-Za-z]:").containsMatchIn(archiveName) &&
                        !archiveName.split('/').contains("..")
                ) { "Invalid library archive path" }

                val relativeName = when {
                    archiveName == "transport_safety_library" ||
                        archiveName == "transport_safety_library/" -> ""
                    archiveName.startsWith("transport_safety_library/") ->
                        archiveName.removePrefix("transport_safety_library/")
                    else -> archiveName
                }

                if (relativeName.isNotBlank() && relativeName != ".") {
                    val output = File(destinationRoot, relativeName).canonicalFile
                    require(output.path.startsWith(rootPath + File.separator)) {
                        "Invalid library archive path"
                    }
                    if (entry.isDirectory) {
                        check(output.mkdirs() || output.isDirectory) {
                            "Could not create library directory"
                        }
                    } else {
                        output.parentFile?.let { parent ->
                            check(parent.mkdirs() || parent.isDirectory) {
                                "Could not create library directory"
                            }
                        }
                        FileOutputStream(output).use { zip.copyTo(it) }
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
    }
}

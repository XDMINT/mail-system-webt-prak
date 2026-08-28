package de.thm.mni.backend.storage

import de.thm.mni.backend.attachment.AttachmentPolicy
import org.springframework.stereotype.Service
import org.springframework.web.multipart.MultipartFile
import java.util.UUID


@Service
class FileStorageService(
    private val fileStorageRepository: FileStorageRepository,
    private val attachmentPolicy: AttachmentPolicy,
) {

    fun saveFile(mailId: UUID?, file: MultipartFile?): StoredAttachment? {
        val safeFile = requireNotNull(file) { "File must not be null" }
        if (safeFile.isEmpty) return null
        attachmentPolicy.validateFileSize(safeFile.size)
        return saveFile(mailId, safeFile.originalFilename ?: "attachment", safeFile.contentType, safeFile.bytes)
    }

    fun saveFile(mailId: UUID?, fileName: String?, contentType: String?, content: ByteArray?): StoredAttachment {
        val safeContent = requireNotNull(content) { "File content must not be null" }
        attachmentPolicy.validateFileSize(safeContent.size.toLong())
        return fileStorageRepository.saveFile(
            mailId,
            attachmentPolicy.normalizeFileName(fileName),
            attachmentPolicy.normalizeContentType(contentType),
            safeContent,
        )
    }

    fun deleteFile(filename: String?) {
        requireNotNull(filename) { "Filename must not be null" }
        return fileStorageRepository.deleteFile(filename)
    }

    fun load(filename: String): StoredFile {
        return fileStorageRepository.load(filename)
    }
}

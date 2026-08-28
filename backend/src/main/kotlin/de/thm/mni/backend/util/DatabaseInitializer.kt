package de.thm.mni.backend.util

import de.thm.mni.backend.mail.Mail
import de.thm.mni.backend.mail.MailRepository
import de.thm.mni.backend.mail.enums.MailStatus
import de.thm.mni.backend.mail.enums.MailType
import de.thm.mni.backend.mailrecord.MailRecord
import de.thm.mni.backend.mailrecord.MailRecordRepository
import de.thm.mni.backend.user.User
import de.thm.mni.backend.user.UserRepository
import de.thm.mni.backend.util.dto.SeedData
import jakarta.transaction.Transactional
import org.springframework.boot.CommandLineRunner
import org.springframework.core.io.ClassPathResource
import org.springframework.stereotype.Component
import tools.jackson.core.type.TypeReference
import tools.jackson.databind.ObjectMapper

@Component
class DatabaseInitializer(
    private val userRepository: UserRepository,
    private val mailRepository: MailRepository,
    private val mailRecordRepository: MailRecordRepository,
): CommandLineRunner {
    @Transactional
    override fun run(vararg args: String) {
        val resource = ClassPathResource("data.json")
        val objectMapper = ObjectMapper()
        val jsonData: SeedData = resource.inputStream.use { inputStream ->
            objectMapper.readValue(inputStream, object : TypeReference<SeedData>() {})
        }

        jsonData.users.forEach { dto ->
            if (!userRepository.existsUserByEmail(dto.email)) {
                userRepository.save(
                    User(
                        firstName = dto.firstName,
                        lastName = dto.lastName,
                        email = dto.email,
                        identityProviderSubject = dto.identityProviderSubject,
                        externalContact = dto.externalContact,
                    )
                )
            }
        }

        jsonData.mails.forEach { dto ->
            val sender = checkNotNull(userRepository.findByEmail(dto.senderEmail)) {
                "Cannot initialize seed mail because sender ${dto.senderEmail} does not exist"
            }

            if (mailRepository.existsBySenderAndSubjectAndContent(sender, dto.subject, dto.content)) {
                return@forEach
            }

            val mail = Mail(
                sender = sender,
                subject = dto.subject,
                content = dto.content,
                attachments = mutableListOf(),
            )
            if (dto.status == MailStatus.SENT) {
                mail.status = MailStatus.SENT
            }
            mail.source = dto.source
            mail.externalMessageId = dto.externalMessageId
            mail.externalSenderEmail = dto.externalSenderEmail
            val createdMail = mailRepository.save(mail)
            this.createMailRecords(createdMail, dto.toEmails, dto.ccEmails, dto.bccEmails)
        }
    }

    private fun createMailRecords(
        mail: Mail,
        to: List<String>,
        cc: List<String>,
        bcc: List<String>,
    ) {
        listOf(
            MailType.TO to to,
            MailType.CC to cc,
            MailType.BCC to bcc,
        ).forEach { (type, recipients) ->
            recipients.forEach { email ->
                mailRecordRepository.save(
                    MailRecord(
                        mail = mail,
                        user = findRequiredSeedRecipient(email),
                        type = type,
                    )
                )
            }
        }
    }

    private fun findRequiredSeedRecipient(email: String): User =
        checkNotNull(userRepository.findUserByEmail(email)) {
            "Cannot initialize seed mail because recipient $email does not exist"
        }
}

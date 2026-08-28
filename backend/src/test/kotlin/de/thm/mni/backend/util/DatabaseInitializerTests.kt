package de.thm.mni.backend.util

import de.thm.mni.backend.mail.Mail
import de.thm.mni.backend.mail.MailRepository
import de.thm.mni.backend.mailrecord.MailRecordRepository
import de.thm.mni.backend.user.User
import de.thm.mni.backend.user.UserRepository
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.Mockito

class DatabaseInitializerTests {
    private val userRepository = Mockito.mock(UserRepository::class.java)
    private val mailRepository = Mockito.mock(MailRepository::class.java)
    private val mailRecordRepository = Mockito.mock(MailRecordRepository::class.java)
    private val initializer = DatabaseInitializer(userRepository, mailRepository, mailRecordRepository)

    @Test
    fun `missing seed sender aborts initialization`() {
        Mockito.`when`(userRepository.existsUserByEmail(Mockito.anyString())).thenReturn(true)
        Mockito.`when`(userRepository.findByEmail(Mockito.anyString())).thenReturn(null)

        val exception = assertThrows(IllegalStateException::class.java) { initializer.run() }

        assertTrue(exception.message!!.contains("sender"))
        Mockito.verifyNoInteractions(mailRecordRepository)
    }

    @Test
    fun `missing seed recipient aborts initialization with a descriptive error`() {
        val sender = User("Seed", "Sender", "seed-sender@example.org")
        Mockito.`when`(userRepository.existsUserByEmail(Mockito.anyString())).thenReturn(true)
        Mockito.`when`(userRepository.findByEmail(Mockito.anyString())).thenReturn(sender)
        Mockito.`when`(userRepository.findUserByEmail(Mockito.anyString())).thenReturn(null)
        Mockito.`when`(mailRepository.existsBySenderAndSubjectAndContent(
            sender,
            "Re: Hello",
            "Got it, Trent. The test email came through perfectly.",
        )).thenReturn(false)
        Mockito.doAnswer { invocation ->
            invocation.arguments[0] as Mail
        }.`when`(mailRepository).save(Mockito.any(Mail::class.java))

        val exception = assertThrows(IllegalStateException::class.java) { initializer.run() }

        assertTrue(exception.message!!.contains("recipient"))
        Mockito.verifyNoInteractions(mailRecordRepository)
    }
}

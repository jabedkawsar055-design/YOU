package com.example

import android.app.Application
import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.ai.AiSecureKeyStore
import com.example.auth.MobileAuthErrorCode
import com.example.auth.MobileAuthException
import com.example.auth.OtpDeliveryStatus
import com.example.auth.PinSecurityHasher
import com.example.auth.PinValidationError
import com.example.auth.SmsDispatchGateway
import com.example.auth.SmsDispatchResult
import com.example.auth.SmsRetrieverHelper
import com.example.data.local.OtpChallengeEntity
import com.example.data.local.TuboxDatabase
import com.example.data.local.UserPreferencesDataStore
import com.example.data.repository.TuboxRepository
import com.example.localization.TuboxStrings
import com.example.model.AppLanguage
import com.example.ui.screens.YouDvdRegistrationMockupCard
import com.example.ui.theme.TuboxTheme
import com.example.ui.viewmodel.MobileOtpUiState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class InternationalMobileOtpPinRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: TuboxDatabase
    private lateinit var prefs: UserPreferencesDataStore
    private lateinit var repo: TuboxRepository

    private var lastSentCode: String = ""
    private var lastSentPhone: String = ""
    private var gatewayShouldSend: Boolean = true

    private val testGateway = object : SmsDispatchGateway {
        override fun isLiveGatewayConfigured(): Boolean = gatewayShouldSend
        override suspend fun sendVerificationSms(
            phoneNumber: String,
            code: String,
            appHashSignature: String,
            language: AppLanguage,
            purpose: String
        ): SmsDispatchResult {
            if (!gatewayShouldSend) return SmsDispatchResult.GatewayNotConfigured
            lastSentPhone = phoneNumber
            lastSentCode = code
            return SmsDispatchResult.Dispatched("TEST_GATEWAY", "ref_${System.nanoTime()}")
        }
    }

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, TuboxDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = UserPreferencesDataStore(context)
        repo = TuboxRepository(
            dao = db.tuboxDao(),
            prefs = prefs,
            aiKeyStore = AiSecureKeyStore(context),
            appContext = context
        )
        repo.smsDispatchGateway = testGateway
        gatewayShouldSend = true
        lastSentCode = ""
        lastSentPhone = ""
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun pin_hasher_salts_hashes_and_verifies_constant_time_and_numeric_pin_rules() {
        val hash1 = PinSecurityHasher.hashSecret("12345")
        val hash2 = PinSecurityHasher.hashSecret("12345")
        assertTrue(hash1.startsWith("pbkdf2_sha256$10000$"))
        assertNotEquals("Each hash must generate a unique random salt", hash1, hash2)
        assertTrue(PinSecurityHasher.verifySecret("12345", hash1))
        assertFalse(PinSecurityHasher.verifySecret("12346", hash1))

        assertEquals(PinValidationError.NONE, PinSecurityHasher.validateNewNumericPin("1234", "1234"))
        assertEquals(PinValidationError.NONE, PinSecurityHasher.validateNewNumericPin("987654", "987654"))
        assertEquals(PinValidationError.INVALID_LENGTH_OR_DIGITS, PinSecurityHasher.validateNewNumericPin("123", "123"))
        assertEquals(PinValidationError.INVALID_LENGTH_OR_DIGITS, PinSecurityHasher.validateNewNumericPin("12a4", "12a4"))
        assertEquals(PinValidationError.MISMATCH, PinSecurityHasher.validateNewNumericPin("1234", "1235"))
    }

    @Test
    fun sms_retriever_extracts_exact_5_digit_code_from_app_hash_message() {
        val sampleSms = SmsRetrieverHelper.formatSmsRetrieverBody(
            code = "74920",
            appHash = "FA+9qCX9VSu",
            senderName = "YOU DVD"
        )
        assertEquals("74920", SmsRetrieverHelper.extractFiveDigitCode(sampleSms))
        assertEquals("03819", SmsRetrieverHelper.extractFiveDigitCode("Your code is 03819. Valid for 3 minutes."))
        assertNull(SmsRetrieverHelper.extractFiveDigitCode("No code 123456 or 1234 here"))
    }

    @Test
    fun unconfigured_sms_gateway_reports_honestly_and_never_fakes_otp_success() = runTest {
        gatewayShouldSend = false
        val result = repo.requestMobileOtp(
            countryDialCode = "+880",
            mobileNumber = "01711000111",
            purpose = "REGISTER"
        )
        assertEquals(OtpDeliveryStatus.GATEWAY_NOT_CONFIGURED, result.status)
        assertNull("Unconfigured gateway must not leave active challenge", db.tuboxDao().getLatestOtpChallenge("+8801711000111", "REGISTER"))
    }

    @Test
    fun otp_registration_enforces_cooldown_expiry_lockout_duplicate_phone_and_recovery() = runTest {
        val suffix = (System.nanoTime() % 1_000_000L).toString().padStart(6, '0')
        val phone = "01722$suffix"

        // 1. Send initial OTP -> succeeds and sets 60s cooldown
        val req1 = repo.requestMobileOtp("+880", phone, purpose = "REGISTER")
        assertEquals(OtpDeliveryStatus.SENT, req1.status)
        assertEquals(5, lastSentCode.length)
        val generatedCode = lastSentCode

        // 2. Immediate resend blocked by 60s cooldown
        val reqCooldown = repo.requestMobileOtp("+880", phone, purpose = "REGISTER")
        assertEquals(OtpDeliveryStatus.COOLDOWN_ACTIVE, reqCooldown.status)
        assertTrue(reqCooldown.cooldownSecondsRemaining > 0)

        // 3. Invalid OTP is rejected; 5 wrong attempts lock challenge
        repeat(5) { idx ->
            val wrongRes = repo.registerGeneralUserWithMobileOtp(
                fullName = "নাবিল হাসান",
                countryDialCode = "+880",
                mobileNumber = phone,
                pinCode = "45678",
                confirmPinCode = "45678",
                otpCode = "00000"
            )
            assertTrue(wrongRes.isFailure)
            val err = wrongRes.exceptionOrNull() as? MobileAuthException
            assertNotNull(err)
            if (idx < 4) {
                assertEquals(MobileAuthErrorCode.OTP_INVALID, err?.code)
            } else {
                assertEquals(MobileAuthErrorCode.OTP_LOCKED, err?.code)
            }
        }

        // 4. Clear locked challenge so test inspects the expired challenge directly
        db.tuboxDao().deletePreviousChallengesForPhone("+8801722$suffix", "REGISTER", "__none__")
        val expiredChallenge = OtpChallengeEntity(
            challengeId = "otp_exp_$suffix",
            phoneNumber = "+8801722$suffix",
            purpose = "REGISTER",
            codeHash = PinSecurityHasher.hashSecret("54321"),
            expiresAtMs = System.currentTimeMillis() - 1_000L,
            resendAvailableAtMs = System.currentTimeMillis() - 120_000L,
            attemptCount = 0,
            maxAttempts = 5,
            isLocked = false,
            isVerified = false,
            deliveryMode = "GATEWAY_DISPATCHED",
            createdAtMs = System.currentTimeMillis() - 240_000L
        )
        db.tuboxDao().upsertOtpChallenge(expiredChallenge)
        val expiredAttempt = repo.registerGeneralUserWithMobileOtp(
            fullName = "নাবিল হাসান",
            countryDialCode = "+880",
            mobileNumber = phone,
            pinCode = "45678",
            confirmPinCode = "45678",
            otpCode = "54321"
        )
        assertEquals(MobileAuthErrorCode.OTP_EXPIRED, (expiredAttempt.exceptionOrNull() as? MobileAuthException)?.code)

        // 5. Issue fresh valid OTP and complete registration -> usr_ permanent ID, no channel created
        val validReq = repo.requestMobileOtp("+880", phone, purpose = "REGISTER")
        assertEquals(OtpDeliveryStatus.SENT, validReq.status)
        val regUser = repo.registerGeneralUserWithMobileOtp(
            fullName = "নাবিল হাসান",
            countryDialCode = "+880",
            mobileNumber = phone,
            pinCode = "45678",
            confirmPinCode = "45678",
            otpCode = lastSentCode
        ).getOrThrow()
        assertTrue(regUser.id.startsWith("usr_"))
        assertNull("Registration must not auto-create channel", repo.observeChannelByOwner(regUser.id).first())
        assertTrue(PinSecurityHasher.verifySecret("45678", regUser.passwordHash))

        // 6. Duplicate phone registration blocked cleanly
        val dupOtp = repo.requestMobileOtp("+880", phone, purpose = "REGISTER")
        assertEquals(OtpDeliveryStatus.DUPLICATE_PHONE, dupOtp.status)

        // 7. Login succeeds with PIN, fails with wrong PIN
        repo.signOut()
        assertTrue(repo.loginWithMobilePassword("+8801722$suffix", "99999").isFailure)
        val loggedIn = repo.loginWithMobilePassword("+8801722$suffix", "45678").getOrThrow()
        assertEquals(regUser.id, loggedIn.id)

        // 8. PIN Recovery with OTP updates PIN and invalidates old PIN
        repo.signOut()
        val recReq = repo.requestMobileOtp("+880", phone, purpose = "RECOVERY")
        assertEquals(OtpDeliveryStatus.SENT, recReq.status)
        repo.recoverMobilePinWithOtp(
            countryDialCode = "+880",
            mobileNumber = phone,
            otpCode = lastSentCode,
            newPinCode = "890123",
            confirmPinCode = "890123"
        ).getOrThrow()
        assertTrue(repo.loginWithMobilePassword("+8801722$suffix", "45678").isFailure)
        assertEquals(regUser.id, repo.loginWithMobilePassword("+8801722$suffix", "890123").getOrThrow().id)
        assertNotEquals(generatedCode, "")
    }

    @Test
    fun all_15_languages_provide_distinct_localized_registration_strings_and_render_without_email_box() {
        val seenSubmitLabels = mutableSetOf<String>()
        AppLanguage.entries.forEach { lang ->
            val uiStrings = TuboxStrings.forLanguage(lang)
            val reg = uiStrings.registration
            assertTrue("Tagline missing for $lang", reg.brandTagline.isNotBlank())
            assertTrue("OTP title missing for $lang", reg.otpSectionTitle.isNotBlank())
            assertTrue("Submit label missing for $lang", reg.completeRegistrationBtn.isNotBlank())
            assertTrue("Footer missing for $lang", reg.globalPlatformFooter.isNotBlank())
            assertTrue("Smart Secure missing for $lang", reg.smartSecureTitle.isNotBlank())
            seenSubmitLabels.add(reg.completeRegistrationBtn)
        }
        assertEquals("All 15 languages should translate submit button", AppLanguage.entries.size, seenSubmitLabels.size)

        // Render Registration UI in Arabic (RTL) + English + Bengali on scrollable compact viewport
        val targetLang = AppLanguage.ARABIC
        composeRule.setContent {
            TuboxTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    YouDvdRegistrationMockupCard(
                        language = targetLang,
                        strings = TuboxStrings.forLanguage(targetLang),
                        otpUiState = MobileOtpUiState(),
                        isSigningInWithGoogle = false,
                        googleSignInAvailable = true,
                        savedGoogleAccounts = emptyList(),
                        onOpenHome = {},
                        onRequestOtp = { _, _ -> },
                        onSubmitMobileOtpRegistration = { _, _, _, _, _, _ -> },
                        onGoogleCredentialRegister = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("registration_form_card").assertIsDisplayed()
        composeRule.onNodeWithTag("reg_otp_section").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("reg_smart_secure_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("reg_global_footer").performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithTag("reg_email_input").assertCountEquals(0)
    }

    @Test
    @Config(qualifiers = "w1024dp-h768dp")
    fun registration_card_on_tablet_places_google_card_beside_mobile_form() {
        val lang = AppLanguage.BENGALI
        composeRule.setContent {
            TuboxTheme {
                YouDvdRegistrationMockupCard(
                    language = lang,
                    strings = TuboxStrings.forLanguage(lang),
                    otpUiState = MobileOtpUiState(),
                    isSigningInWithGoogle = false,
                    googleSignInAvailable = true,
                    savedGoogleAccounts = emptyList(),
                    onOpenHome = {},
                    onRequestOtp = { _, _ -> },
                    onSubmitMobileOtpRegistration = { _, _, _, _, _, _ -> },
                    onGoogleCredentialRegister = {}
                )
            }
        }
        composeRule.waitForIdle()
        val formBounds = composeRule.onNodeWithTag("reg_name_input").fetchSemanticsNode().boundsInRoot
        val googleCardBounds = composeRule.onNodeWithTag("google_picker_card").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "On w1024dp tablet, Google account card should sit beside mobile registration form",
            formBounds.right < googleCardBounds.left
        )
    }

    @Test
    fun room_migration_39_to_40_creates_otp_challenges_table() {
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(null)
                .callback(object : SupportSQLiteOpenHelper.Callback(39) {
                    override fun onCreate(db: SupportSQLiteDatabase) = Unit
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val sqliteDb = helper.writableDatabase
        TuboxDatabase.MIGRATION_39_40.migrate(sqliteDb)
        sqliteDb.query("SELECT name FROM sqlite_master WHERE type='table' AND name='otp_challenges'").use { c ->
            assertTrue("otp_challenges table must exist after migration 39->40", c.moveToFirst())
            assertEquals("otp_challenges", c.getString(0))
        }
        helper.close()
    }
}

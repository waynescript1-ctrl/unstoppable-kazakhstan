package io.horizontalsystems.architecture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The cashier's network surface, read off the source (docs/THREAT_MODEL.md, claim 65): which
 * hosts the cashier and the sources it takes data from can reach, and that issuing an order,
 * building its link, the receipt and the Z-report are computed without any of them.
 */
class CashierNetworkSurfaceTest {

    @Test
    fun theCashierCodeNamesNoHost() {
        val files = CASHIER_DIR.listFiles { f -> f.extension == "kt" }.orEmpty().toList()
        assertTrue("found ${files.size} cashier files", files.size >= MIN_CASHIER_FILES)
        files.forEach { file ->
            assertEquals(file.name, emptySet<String>(), hostsIn(file))
            assertTrue("${file.name} names a URL", "://" !in file.readText().withoutComments())
        }
    }

    @Test
    fun theCashiersSourcesReachOnlyTheListedHosts() {
        // lightwalletd: upstream's server list and the testnet server; the ZEC price: the market
        // API of the build (debug, release); the tenge rate: the National Bank of Kazakhstan
        val found = SOURCE_FILES.flatMap { hostsIn(File(PROJECT_ROOT, it)) }.toSet() + marketApiHosts()
        assertEquals(ALLOWED_HOSTS, found)
    }

    @Test
    fun orderLinkReceiptAndZReportAreComputedWithoutTheNetwork() {
        val steps = PURE_STEPS.map { File(CASHIER_DIR, "$it.kt") }
        val checked = (steps + steps.flatMap { projectImportsOf(it) }).toSet()
        assertTrue("checked ${checked.size} files", checked.size >= steps.size + MIN_HELPERS)
        checked.forEach { file ->
            val text = file.readText()
            importsOf(text).forEach { import ->
                val network = NETWORK_PACKAGES.any { import.startsWith(it) } && import !in PARSING_ONLY
                assertTrue("${file.name} imports $import", !network && !import.startsWith("kotlinx.coroutines"))
            }
            val code = text.withoutCommentsAndLiteralText()
            (NETWORK_CALLS + APP_SERVICES).forEach { assertTrue("${file.name} uses $it", it !in code) }
            assertTrue("${file.name} has a suspend function", !SUSPEND.containsMatchIn(code))
        }
    }

    private fun hostsIn(file: File): Set<String> =
        HOST_LITERAL.findAll(file.readText().withoutComments()).map { it.groupValues[1] }.toSet()

    private fun marketApiHosts(): Set<String> =
        MARKET_API_URL.findAll(File(PROJECT_ROOT, "app/build.gradle.kts").readText()).map { it.groupValues[1] }.toSet()

    private fun importsOf(text: String) = IMPORT.findAll(text).map { it.groupValues[1] }.toList()

    // The project files a step imports directly (its helpers), found by their simple name.
    private fun projectImportsOf(file: File): List<File> =
        importsOf(file.readText())
            .filter { it.startsWith("io.horizontalsystems.walletkit.") }
            .mapNotNull { name -> MAIN_SOURCES.firstOrNull { it.name == "${name.substringAfterLast('.')}.kt" } }

    private companion object {
        val PROJECT_ROOT = File("..")
        val CASHIER_DIR = File(
            PROJECT_ROOT,
            "walletkit-chain-zcash/src/main/java/io/horizontalsystems/walletkit/modules/zcashcashier",
        )
        val MAIN_SOURCES: List<File> by lazy {
            listOf("walletkit", "walletkit-chain-zcash")
                .flatMap { File(PROJECT_ROOT, "$it/src/main/java").walkTopDown().filter { f -> f.extension == "kt" }.toList() }
        }
        const val MIN_CASHIER_FILES = 30
        const val MIN_HELPERS = 5

        val SOURCE_FILES = listOf(
            "walletkit/src/main/java/io/horizontalsystems/walletkit/core/managers/ZcashLightWalletEndpointManager.kt",
            "walletkit-chain-zcash/src/main/java/io/horizontalsystems/walletkit/chain/zcash/ZcashNetworkSelector.kt",
            "walletkit-chain-zcash/src/main/java/io/horizontalsystems/walletkit/chain/zcash/ZcashChainPlugin.kt",
            "walletkit/src/main/java/io/horizontalsystems/walletkit/core/managers/MarketKitWrapper.kt",
            "walletkit/src/main/java/io/horizontalsystems/walletkit/core/managers/FallbackFiatRates.kt",
        )
        val ALLOWED_HOSTS = setOf(
            "zec.rocks", "na.zec.rocks", "sa.zec.rocks", "eu.zec.rocks", "ap.zec.rocks",
            "us.zec.stardust.rest", "eu.zec.stardust.rest", "testnet.zec.rocks",
            "api-dev.blocksdecoded.com", "api.blocksdecoded.com",
            "nationalbank.kz",
        )

        // Issuing an order, its memo and link, the amount and rate, tips and products, the link
        // check, the remainder and shop links, matching, the receipt, the Z-report and its QR.
        val PURE_STEPS = listOf(
            "CashierLedger", "OrderMemo", "CashierInvoice", "CashierAmount", "CashierRate", "CashierTip",
            "CashierProduct", "CashierLinkCheck", "CashierRemainder", "CashierShopLink", "CashierMatch",
            "CashierReceipt", "CashierZReport", "CashierShiftQr",
        )

        // A string literal that is a host, or a URL whose host is taken.
        val HOST_LITERAL = Regex(""""(?:https?://)?((?:[a-z0-9-]+\.)+[a-z]{2,})(?::\d+)?(?:[/?][^"]*)?"""")
        val MARKET_API_URL = Regex(""""MARKET_API_BASE_URL",\s*"https://([^"/]+)"""")
        val IMPORT = Regex("""(?m)^import\s+([\w.]+)""")
        val SUSPEND = Regex("""\bsuspend\s+fun\b""")
        val NETWORK_PACKAGES = listOf(
            "java.net", "javax.net", "okhttp3", "retrofit2", "io.ktor", "io.grpc", "android.webkit", "android.net.http",
        )

        // java.net.URI only parses text (the ZIP-321 parser); it opens nothing.
        val PARSING_ONLY = setOf("java.net.URI")
        val NETWORK_CALLS = listOf("openConnection", "HttpURLConnection", "Socket(", "URL(")

        // The app's services that reach a server: the price kit, the wallet's adapters and the SDK.
        val APP_SERVICES = listOf("App.", "marketKit", "adapterManager", "Synchronizer")
    }
}

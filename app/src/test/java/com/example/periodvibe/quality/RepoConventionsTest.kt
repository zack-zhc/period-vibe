package com.example.periodvibe.quality

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.periodvibe.ui.theme.AppSpacing
import com.example.periodvibe.ui.theme.OnPhaseFollicularInkLight
import com.example.periodvibe.ui.theme.OnPhaseLutealInkLight
import com.example.periodvibe.ui.theme.OnPhaseMenstrualInkLight
import com.example.periodvibe.ui.theme.OnPhaseOvulationInkLight
import com.example.periodvibe.ui.theme.OnPrimaryContainerSupportingDark
import com.example.periodvibe.ui.theme.OnPrimaryContainerSupportingLight
import com.example.periodvibe.ui.theme.OnSurfaceDark
import com.example.periodvibe.ui.theme.OnSurfaceLight
import com.example.periodvibe.ui.theme.OnSysGreenDark
import com.example.periodvibe.ui.theme.OnSysGreenLight
import com.example.periodvibe.ui.theme.PhaseFollicularHeroLight
import com.example.periodvibe.ui.theme.PhaseLutealHeroLight
import com.example.periodvibe.ui.theme.PhaseMenstrualHeroLight
import com.example.periodvibe.ui.theme.PhaseOvulationHeroLight
import com.example.periodvibe.ui.theme.PrimaryContainerDark
import com.example.periodvibe.ui.theme.PrimaryContainerLight
import com.example.periodvibe.ui.theme.SurfaceContainerLowDark
import com.example.periodvibe.ui.theme.SurfaceContainerLowLight
import com.example.periodvibe.ui.theme.SurfaceDark
import com.example.periodvibe.ui.theme.SurfaceLight
import com.example.periodvibe.ui.theme.SysGreenDark
import com.example.periodvibe.ui.theme.SysGreenLight
import com.example.periodvibe.ui.theme.Typography as ProjectTypography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import java.util.concurrent.TimeUnit
import javax.xml.parsers.DocumentBuilderFactory

class RepoConventionsTest {

    private val repoRoot: File = generateSequence(File(System.getProperty("user.dir") ?: ".")) { it.parentFile }
        .firstOrNull { File(it, "settings.gradle.kts").isFile && File(it, "app/src/main").isDirectory }
        ?: error("repo root not found from ${System.getProperty("user.dir") ?: "."}")

    private fun appSourceFiles(vararg roots: String): List<File> =
        roots.flatMap { root ->
            File(repoRoot, "app/src/$root").walkTopDown()
                .filter { it.isFile && it.extension == "kt" }
                .toList()
        }


    private data class CommentLine(val line: Int, val text: String)

    private fun commentsIn(source: String): List<CommentLine> {
        val out = mutableListOf<CommentLine>()
        var i = 0
        var line = 1
        while (i < source.length) {
            val c = source[i]
            when {
                c == '\n' -> {
                    line++
                    i++
                }

                c == '"' -> {
                    if (source.startsWith("\"\"\"", i)) {
                        i += 3
                        while (i < source.length && !source.startsWith("\"\"\"", i)) {
                            if (source[i] == '\n') line++
                            i++
                        }
                        i = minOf(source.length, i + 3)
                    } else {
                        i++
                        while (i < source.length) {
                            val ch = source[i]
                            if (ch == '\\') {
                                i += 2
                                continue
                            }
                            if (ch == '"') {
                                i++
                                break
                            }
                            if (ch == '\n') line++
                            i++
                        }
                    }
                }

                c == '\'' -> {
                    i++
                    while (i < source.length) {
                        val ch = source[i]
                        if (ch == '\\') {
                            i += 2
                            continue
                        }
                        if (ch == '\'') {
                            i++
                            break
                        }
                        i++
                    }
                }

                source.startsWith("//", i) -> {
                    val startLine = line
                    val end = source.indexOf('\n', i).let { if (it < 0) source.length else it }
                    out += CommentLine(startLine, source.substring(i, end).trimEnd())
                    i = end
                }

                source.startsWith("/*", i) -> {
                    val startLine = line
                    val end = source.indexOf("*/", i + 2).let { if (it < 0) source.length else it }
                    val body = source.substring(i + 2, end)
                    body.split("\n").forEachIndexed { offset, bodyLine ->
                        out += CommentLine(startLine + offset, bodyLine.trim())
                    }
                    line += body.count { it == '\n' }
                    i = minOf(source.length, end + 2)
                }

                else -> i++
            }
        }
        return out
    }

    @Test
    fun `Kotlin comments are allowlisted workarounds or machine directives only`() {
        val allowlistFile = File(repoRoot, "tools/conventions/comment-allowlist.txt")
        assertTrue("missing ${allowlistFile.path}", allowlistFile.isFile)
        val allowlist = allowlistFile.readLines().map { it.trim() }.filter { it.isNotEmpty() }.toSet()

        val offenders = mutableListOf<String>()
        appSourceFiles("main", "test", "androidTest", "debug").forEach { file ->
            commentsIn(file.readText()).forEach { comment ->
                val normalized = comment.text
                    .removePrefix("//")
                    .removePrefix("/*")
                    .removePrefix("*")
                    .removeSuffix("*/")
                    .trim()
                if (normalized.isEmpty()) return@forEach
                if (normalized.startsWith("noinspection")) return@forEach
                if (normalized.startsWith("language=")) return@forEach
                if (normalized !in allowlist) {
                    offenders += "${file.relativeTo(repoRoot).invariantSeparatorsPath}:${comment.line}: ${comment.text}"
                }
            }
        }
        assertTrue(
            "new comments are banned (move knowledge to docs/tests/naming); allowlist only in " +
                "tools/conventions/comment-allowlist.txt:\n" + offenders.joinToString("\n"),
            offenders.isEmpty()
        )
    }


    private data class StringResource(val kind: String, val texts: List<String>)

    private fun parseResources(file: File): Map<String, StringResource> {
        assertTrue("missing ${file.path}", file.isFile)
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val root = document.documentElement
        val resources = LinkedHashMap<String, StringResource>()
        for (index in 0 until root.childNodes.length) {
            val node = root.childNodes.item(index)
            if (node !is Element) continue
            val name = node.getAttribute("name")
            when (node.tagName) {
                "string" -> resources[name] = StringResource("string", listOf(node.textContent))
                "string-array" -> resources[name] = StringResource(
                    "string-array",
                    childTexts(node, includeQuantity = false)
                )

                "plurals" -> resources[name] = StringResource(
                    "plurals",
                    childTexts(node, includeQuantity = true)
                )
            }
        }
        return resources
    }

    private fun childTexts(parent: Element, includeQuantity: Boolean): List<String> {
        val texts = mutableListOf<String>()
        for (index in 0 until parent.childNodes.length) {
            val child = parent.childNodes.item(index)
            if (child is Element && child.tagName == "item") {
                val quantity = if (includeQuantity) child.getAttribute("quantity") else ""
                texts += "$quantity=${child.textContent}"
            }
        }
        return texts
    }

    private fun placeholders(text: String): List<String> {
        val specs = mutableListOf<String>()
        var i = 0
        while (i < text.length) {
            if (text[i] != '%') {
                i++
                continue
            }
            if (i + 1 < text.length && text[i + 1] == '%') {
                i += 2
                continue
            }
            val match = Regex("""^%(\d+)\$([sd])""").find(text.substring(i))
            if (match == null) {
                specs += "INVALID:${text.substring(i, minOf(text.length, i + 8))}"
                i++
            } else {
                specs += "%${match.groupValues[1]}$${match.groupValues[2]}"
                i += match.value.length
            }
        }
        return specs
    }

    private val allowedKeyPrefixes = setOf(
        "home", "cal", "history", "stat", "set", "onb", "setup", "pin", "applock",
        "period", "phase", "symptom", "mood", "flow", "notif", "widget", "import",
        "csv", "dlg", "nav", "error", "dev", "record",
    )

    @Test
    fun `string resources are mirrored across zh and en with positional placeholders`() {
        val zh = parseResources(File(repoRoot, "app/src/main/res/values/strings.xml"))
        val en = parseResources(File(repoRoot, "app/src/main/res/values-en/strings.xml"))

        assertEquals(
            "zh/en key sets differ: only-zh=${zh.keys - en.keys}, only-en=${en.keys - zh.keys}",
            zh.keys, en.keys
        )
        zh.forEach { (key, zhResource) ->
            val enResource = en.getValue(key)
            assertEquals("$key: resource kind differs", zhResource.kind, enResource.kind)
            if (zhResource.kind == "plurals") {
                val zhQuantities = zhResource.texts.map { it.substringBefore('=') }.toSet()
                val enQuantities = enResource.texts.map { it.substringBefore('=') }.toSet()
                assertTrue("$key: Chinese plurals need an 'other' item", "other" in zhQuantities)
                assertTrue(
                    "$key: English plurals must cover every Chinese quantity",
                    enQuantities.containsAll(zhQuantities)
                )
            } else {
                assertEquals("$key: item count differs", zhResource.texts.size, enResource.texts.size)
            }
            zhResource.texts.forEach { text ->
                assertTrue(
                    "$key: placeholders must be positional %1\$s / %1\$d, got " +
                        placeholders(text).filter { it.startsWith("INVALID") },
                    placeholders(text).none { it.startsWith("INVALID") }
                )
            }
            enResource.texts.forEach { text ->
                assertTrue(
                    "$key: placeholders must be positional %1\$s / %1\$d, got " +
                        placeholders(text).filter { it.startsWith("INVALID") },
                    placeholders(text).none { it.startsWith("INVALID") }
                )
            }
        }
    }

    @Test
    fun `string keys use the documented screen prefixes`() {
        val resources = parseResources(File(repoRoot, "app/src/main/res/values/strings.xml"))
        val offenders = resources.keys.filter { key ->
            if (key == "app_name") return@filter false
            key.substringBefore('_') !in allowedKeyPrefixes
        }
        assertTrue(
            "string keys must start with one of $allowedKeyPrefixes (or be a documented global): $offenders",
            offenders.isEmpty()
        )
    }


    private fun mainKotlinFiles(): List<File> = appSourceFiles("main")

    @Test
    fun `main sources never collect state without lifecycle`() {
        val offenders = mainKotlinFiles().filter { it.readText().contains("collectAsState(") }
            .map { it.relativeTo(repoRoot).invariantSeparatorsPath }
        assertTrue("use collectAsStateWithLifecycle() instead: $offenders", offenders.isEmpty())
    }

    @Test
    fun `raw color literals live only in the theme package`() {
        val offenders = mainKotlinFiles()
            .filter { !it.relativeTo(repoRoot).invariantSeparatorsPath.contains("/ui/theme/") }
            .filter { it.readText().contains("Color(0x") }
            .map { it.relativeTo(repoRoot).invariantSeparatorsPath }
        assertTrue("colors must come from colorScheme/extendedColors/phase tokens: $offenders", offenders.isEmpty())
    }

    @Test
    fun `UI source files do not touch dispatchers`() {
        val offenders = mainKotlinFiles()
            .filter { it.relativeTo(repoRoot).invariantSeparatorsPath.contains("/ui/") }
            .filter { !it.name.endsWith("ViewModel.kt") }
            .filter { !it.relativeTo(repoRoot).invariantSeparatorsPath.contains("/ui/widget/") }
            .filter { it.readText().contains("Dispatchers") }
            .map { it.relativeTo(repoRoot).invariantSeparatorsPath }
        assertTrue("no dispatcher switching in composables/screens: $offenders", offenders.isEmpty())
    }

    @Test
    fun `domain layer is android free`() {
        val offenders = appSourceFiles("main")
            .filter { it.relativeTo(repoRoot).invariantSeparatorsPath.contains("/domain/") }
            .flatMap { file ->
                Regex("""^import\s+([\w.]+)""", RegexOption.MULTILINE)
                    .findAll(file.readText())
                    .map { it.groupValues[1] }
                    .filter { it.startsWith("android.") || (it.startsWith("androidx.") && it != "androidx.compose.runtime.Immutable") }
                    .map { "${file.relativeTo(repoRoot).invariantSeparatorsPath}: $it" }
            }
        assertTrue("domain must be pure Kotlin (+ @Immutable): $offenders", offenders.isEmpty())
    }

    @Test
    fun `viewmodels never inject DAOs`() {
        val offenders = appSourceFiles("main")
            .filter { it.name.endsWith("ViewModel.kt") }
            .filter { it.readText().contains("data.local.dao") }
            .map { it.relativeTo(repoRoot).invariantSeparatorsPath }
        assertTrue("viewmodels must go through repository/usecase: $offenders", offenders.isEmpty())
    }

    @Test
    fun `preview functions are private and named after their scenario`() {
        val offenders = mutableListOf<String>()
        mainKotlinFiles().forEach { file ->
            val lines = file.readLines()
            lines.forEachIndexed { index, line ->
                if (!line.trimStart().startsWith("@Preview")) return@forEachIndexed
                val declaration = (index + 1..minOf(index + 30, lines.lastIndex))
                    .map { lines[it].trim() }
                    .firstOrNull { it.startsWith("fun ") || it.startsWith("private fun ") }
                    ?: run {
                        offenders += "${file.relativeTo(repoRoot).invariantSeparatorsPath}:${index + 1}: no function after @Preview"
                        return@forEachIndexed
                    }
                val name = Regex("""fun\s+(\w+)""").find(declaration)?.groupValues?.get(1).orEmpty()
                if (!declaration.startsWith("private fun ") || !name.contains("Preview")) {
                    offenders += "${file.relativeTo(repoRoot).invariantSeparatorsPath}:${index + 1}: $declaration"
                }
            }
        }
        assertTrue("previews must be private fun XxxPreview(): $offenders", offenders.isEmpty())
    }


    private fun luminance(color: Color): Double = color.luminance().toDouble()

    private fun contrast(foreground: Color, background: Color): Double {
        val a = luminance(foreground)
        val b = luminance(background)
        val lighter = maxOf(a, b)
        val darker = minOf(a, b)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun assertContrast(foreground: Color, background: Color, minimum: Double, label: String) {
        val ratio = contrast(foreground, background)
        assertTrue("$label contrast is %.2f:1, needs >= %.1f:1".format(ratio, minimum), ratio >= minimum)
    }

    @Test
    fun `text on surfaces meets wcag aa`() {
        assertContrast(OnSurfaceLight, SurfaceLight, 4.5, "light onSurface/surface")
        assertContrast(OnSurfaceLight, SurfaceContainerLowLight, 4.5, "light onSurface/card")
        assertContrast(OnSurfaceDark, SurfaceDark, 4.5, "dark onSurface/surface")
        assertContrast(OnSurfaceDark, SurfaceContainerLowDark, 4.5, "dark onSurface/card")
        assertContrast(
            OnPrimaryContainerSupportingLight, PrimaryContainerLight, 4.5,
            "light supporting text on primaryContainer"
        )
        assertContrast(
            OnPrimaryContainerSupportingDark, PrimaryContainerDark, 4.5,
            "dark supporting text on primaryContainer"
        )
        assertContrast(OnSysGreenLight, SysGreenLight, 4.5, "light onSysGreen/sysGreen")
        assertContrast(OnSysGreenDark, SysGreenDark, 4.5, "dark onSysGreen/sysGreen")
    }

    @Test
    fun `hero ink meets wcag aa on hero container`() {
        assertContrast(OnPhaseMenstrualInkLight, PhaseMenstrualHeroLight, 4.5, "menstrual hero")
        assertContrast(OnPhaseFollicularInkLight, PhaseFollicularHeroLight, 4.5, "follicular hero")
        assertContrast(OnPhaseOvulationInkLight, PhaseOvulationHeroLight, 4.5, "ovulation hero")
        assertContrast(OnPhaseLutealInkLight, PhaseLutealHeroLight, 4.5, "luteal hero")
    }

    @Test
    fun `card surface stays lighter than page surface in both themes`() {
        assertTrue(
            "light: card must be lighter than page (borderless card hierarchy)",
            luminance(SurfaceContainerLowLight) > luminance(SurfaceLight)
        )
        assertTrue(
            "dark: card must be lighter than page (borderless card hierarchy)",
            luminance(SurfaceContainerLowDark) > luminance(SurfaceDark)
        )
    }

    @Test
    fun `typography scale is monotonic and body text keeps generous line height`() {
        val scale = listOf(
            ProjectTypography.displayLarge, ProjectTypography.displayMedium, ProjectTypography.displaySmall,
            ProjectTypography.headlineLarge, ProjectTypography.headlineMedium, ProjectTypography.headlineSmall,
            ProjectTypography.titleLarge, ProjectTypography.titleMedium, ProjectTypography.titleSmall,
            ProjectTypography.bodyLarge, ProjectTypography.bodyMedium, ProjectTypography.bodySmall,
            ProjectTypography.labelLarge, ProjectTypography.labelMedium, ProjectTypography.labelSmall,
        )
        scale.forEach { style ->
            assertNotNull("typography style missing a size", style.fontSize)
            assertTrue("font size must be positive", style.fontSize.value > 0f)
            assertTrue(
                "line height must not be smaller than font size (${style.fontSize} / ${style.lineHeight})",
                style.lineHeight.value >= style.fontSize.value
            )
        }
        val displayHeadlineTitle = listOf(
            ProjectTypography.displayLarge, ProjectTypography.displayMedium, ProjectTypography.displaySmall,
            ProjectTypography.headlineLarge, ProjectTypography.headlineMedium, ProjectTypography.headlineSmall,
            ProjectTypography.titleLarge, ProjectTypography.titleMedium, ProjectTypography.titleSmall,
        ).map { it.fontSize.value }
        assertEquals(
            "display/headline/title sizes must shrink down the hierarchy",
            displayHeadlineTitle.sortedDescending(), displayHeadlineTitle
        )
        val body = listOf(
            ProjectTypography.bodyLarge, ProjectTypography.bodyMedium, ProjectTypography.bodySmall
        ).map { it.fontSize.value }
        assertEquals("body sizes must shrink down the hierarchy", body.sortedDescending(), body)
        val label = listOf(
            ProjectTypography.labelLarge, ProjectTypography.labelMedium, ProjectTypography.labelSmall
        ).map { it.fontSize.value }
        assertEquals("label sizes must shrink down the hierarchy", label.sortedDescending(), label)
        listOf(ProjectTypography.bodyLarge, ProjectTypography.bodyMedium, ProjectTypography.bodySmall).forEach {
            val ratio = it.lineHeight.value / it.fontSize.value
            assertTrue("body line height ratio $ratio must stay near 1.5", ratio in 1.3f..1.7f)
        }
    }

    @Test
    fun `spacing scale is strictly increasing`() {
        val scale = listOf(
            AppSpacing.xxs, AppSpacing.xs, AppSpacing.sm, AppSpacing.md, AppSpacing.lg,
            AppSpacing.xl, AppSpacing.xxl, AppSpacing.xxxl, AppSpacing.huge,
        ).map { it.value }
        assertEquals("AppSpacing must stay ordered", scale.sorted(), scale)
        assertEquals("AppSpacing must stay distinct", scale.size, scale.distinct().size)
    }


    private val versionPolicyBaseline = "fc37b70751ae6433694550da1fa044087a5cf8c1"

    private data class Version(val name: String, val code: Int)

    private data class Semver(val major: Int, val minor: Int, val patch: Int) : Comparable<Semver> {
        override fun compareTo(other: Semver): Int =
            compareValuesBy(this, other, { it.major }, { it.minor }, { it.patch })
    }

    private fun parseVersion(text: String, where: String): Version {
        val name = Regex("""versionName\s*=\s*"([^"]+)"""")
            .find(text)?.groupValues?.get(1) ?: error("$where: versionName missing")
        val code = Regex("""versionCode\s*=\s*(\d+)""")
            .find(text)?.groupValues?.get(1)?.toInt() ?: error("$where: versionCode missing")
        return Version(name, code)
    }

    private fun parseSemver(name: String, where: String): Semver {
        val match = Regex("""^(\d+)\.(\d+)\.(\d+)$""").find(name)
            ?: error("$where: versionName '$name' is not MAJOR.MINOR.PATCH")
        return Semver(
            match.groupValues[1].toInt(),
            match.groupValues[2].toInt(),
            match.groupValues[3].toInt(),
        )
    }

    private fun git(vararg args: String): String {
        val process = ProcessBuilder(listOf("git", "-C", repoRoot.absolutePath) + args)
            .redirectErrorStream(true)
            .start()
        val output = process.inputStream.bufferedReader().readText()
        if (!process.waitFor(60, TimeUnit.SECONDS)) {
            process.destroyForcibly()
            fail("git ${args.joinToString(" ")} timed out")
        }
        if (process.exitValue() != 0) {
            fail("git ${args.joinToString(" ")} failed: $output")
        }
        return output
    }

    @Test
    fun `every release after the policy baseline bumps versionName and versionCode together`() {
        val buildFile = "app/build.gradle.kts"
        val current = parseVersion(File(repoRoot, buildFile).readText(), "current")
        parseSemver(current.name, "current")

        val baselineExists = try {
            git("cat-file", "-e", "$versionPolicyBaseline^{commit}")
            true
        } catch (ignored: AssertionError) {
            false
        }
        if (!baselineExists) {
            fail("version policy baseline commit $versionPolicyBaseline is missing from git history")
        }
        val baselineVersion = parseVersion(
            git("show", "$versionPolicyBaseline:$buildFile"),
            "baseline"
        )

        val commits = git(
            "log", "--reverse", "--format=%H", "$versionPolicyBaseline..HEAD", "--", buildFile
        ).lines().filter { it.isNotBlank() }

        var previous = baselineVersion
        commits.forEach { commit ->
            val version = parseVersion(git("show", "$commit:$buildFile"), commit)
            if (version != previous) {
                val where = "commit ${commit.take(12)} (${previous.name}/${previous.code} -> ${version.name}/${version.code})"
                val previousSemver = parseSemver(previous.name, where)
                val nextSemver = parseSemver(version.name, where)
                assertTrue("$where: versionCode must increase", version.code > previous.code)
                assertTrue("$where: versionName must increase", nextSemver > previousSemver)
                if (nextSemver.major > previousSemver.major) {
                    assertEquals("$where: minor must reset on MAJOR", 0, nextSemver.minor)
                    assertEquals("$where: patch must reset on MAJOR", 0, nextSemver.patch)
                } else if (nextSemver.minor > previousSemver.minor) {
                    assertEquals("$where: major must not change on MINOR", previousSemver.major, nextSemver.major)
                    assertEquals("$where: patch must reset on MINOR", 0, nextSemver.patch)
                } else {
                    assertEquals("$where: major must not change on PATCH", previousSemver.major, nextSemver.major)
                    assertEquals("$where: minor must not change on PATCH", previousSemver.minor, nextSemver.minor)
                }
            }
            previous = version
        }
        assertEquals("current build file disagrees with git history", previous, current)
    }

    @Test
    fun `agent-facing markdown surface stays pruned`() {
        val allowedMarkdown = setOf("AGENTS.md", "AGENT-TEXT-AUDIT.md")
        val skippedDirs = setOf(
            "build", ".git", ".gradle", ".idea", ".worktrees", ".kotlin", ".zcode", ".claude", "design-preview",
        )
        val prose = repoRoot.walkTopDown()
            .onEnter { it.name !in skippedDirs }
            .filter { it.isFile && it.extension == "md" }
            .map { it.relativeTo(repoRoot).invariantSeparatorsPath }
            .filter { it !in allowedMarkdown }
            .toList()
        assertTrue(
            "markdown that failed the ablation must not come back; put decisions into AGENTS.md, tests, " +
                "or the commit message: $prose",
            prose.isEmpty()
        )
        assertTrue(
            ".claude/skills duplicates harness-global skills and must not be copied into the workspace",
            !File(repoRoot, ".claude/skills").exists()
        )
    }
}

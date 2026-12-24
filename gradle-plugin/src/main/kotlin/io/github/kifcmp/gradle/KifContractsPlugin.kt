package io.github.kifcmp.gradle

import org.gradle.api.DefaultTask
import org.gradle.api.Named
import org.gradle.api.NamedDomainObjectContainer
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.SkipWhenEmpty
import org.gradle.api.tasks.TaskAction
import javax.inject.Inject

/**
 * ```
 * plugins { id("io.github.volkovsavsa.kifcmp.contracts") }
 *
 * kifContracts {
 *     sources.from("src/commonMain/kotlin/com/example/LoginContract.kt")
 *     swift("tests") {
 *         file.set(rootProject.file("iosApp/AppTests/Generated/KifContracts.swift"))
 *     }
 *     swift("app") {
 *         file.set(rootProject.file("iosApp/App/Generated/ScreenIds.swift"))
 *         idType.set("String")
 *         rootName.set("ScreenIds")
 *     }
 * }
 * ```
 * `./gradlew generateKifSwiftContracts` writes every configured file.
 */
public abstract class KifContractsExtension @Inject constructor(objects: ObjectFactory) {
    /** Kotlin files with contracts. */
    public abstract val sources: ConfigurableFileCollection

    public val swift: NamedDomainObjectContainer<KifSwiftOutput> =
        objects.domainObjectContainer(KifSwiftOutput::class.java)

    public fun swift(name: String, configure: KifSwiftOutput.() -> Unit) {
        swift.register(name) { it.configure() }
    }
}

public abstract class KifSwiftOutput @Inject constructor(private val outputName: String) : Named {
    override fun getName(): String = outputName

    public abstract val file: RegularFileProperty

    /** Name of the Swift enum that wraps everything, so it never clashes with exported Kotlin types. */
    public abstract val rootName: Property<String>

    /** Swift access level: `internal` (default) or `public`. */
    public abstract val accessLevel: Property<String>

    /**
     * `KifId` (default): constants for test targets, the file imports KIFCMPCore.
     * `String`: plain strings for app code, no test dependency.
     */
    public abstract val idType: Property<String>
}

@CacheableTask
public abstract class KifSwiftContractsTask : DefaultTask() {
    @get:InputFiles
    @get:SkipWhenEmpty
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    public abstract val sources: ConfigurableFileCollection

    @get:Input
    public abstract val rootName: Property<String>

    @get:Input
    public abstract val accessLevel: Property<String>

    @get:Input
    public abstract val idType: Property<String>

    @get:OutputFile
    public abstract val swiftOutput: RegularFileProperty

    @TaskAction
    public fun generate() {
        val files = sources.files.filter { it.isFile }.sortedBy { it.name }
        val nodes = files.flatMap { KotlinContractParser.parse(it.readText()) }
        val swift = SwiftContractWriter.write(
            rootName = rootName.get(),
            accessLevel = accessLevel.get().let { if (it == "internal") "" else it },
            nodes = nodes,
            sourceNames = files.map { it.name },
            idType = SwiftContractWriter.IdType.parse(idType.get()),
        )
        val output = swiftOutput.get().asFile
        output.parentFile.mkdirs()
        output.writeText(swift)
        val count = swift.lines().count { "static let" in it }
        logger.lifecycle("KIF-CMP: $count identifiers from ${files.size} file(s) -> ${output.path}")
    }
}

public class KifContractsPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        val extension = project.extensions.create("kifContracts", KifContractsExtension::class.java)
        val aggregate = project.tasks.register("generateKifSwiftContracts") { task ->
            task.group = "kif-cmp"
            task.description = "Generates every Swift file configured in kifContracts."
        }
        extension.swift.all { output ->
            output.rootName.convention("KifContracts")
            output.accessLevel.convention("internal")
            output.idType.convention("KifId")
            val taskName = "generateKifSwiftContracts" + output.name.replaceFirstChar { it.uppercase() }
            val task = project.tasks.register(taskName, KifSwiftContractsTask::class.java) { task ->
                task.group = "kif-cmp"
                task.description = "Generates Swift identifiers '${output.name}' from Kotlin screen contracts."
                task.sources.from(extension.sources)
                task.rootName.set(output.rootName)
                task.accessLevel.set(output.accessLevel)
                task.idType.set(output.idType)
                task.swiftOutput.set(output.file)
            }
            aggregate.configure { it.dependsOn(task) }
        }
    }
}

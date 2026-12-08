package io.github.mridang.gradle.missinglink;

import com.spotify.missinglink.ArtifactLoader;
import com.spotify.missinglink.Conflict;
import com.spotify.missinglink.ConflictChecker;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import groovy.lang.Closure;
import io.github.mridang.gradle.missinglink.artifacts.BootstrapArtifacts;
import io.github.mridang.gradle.missinglink.artifacts.ClasspathArtifacts;
import io.github.mridang.gradle.missinglink.reports.HTMLReport;
import io.github.mridang.gradle.missinglink.reports.SARIFReport;
import io.github.mridang.gradle.missinglink.reports.XMLReport;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.inject.Inject;
import org.gradle.api.Action;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.Project;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.model.ObjectFactory;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.reporting.Reporting;
import org.gradle.api.tasks.CacheableTask;
import org.gradle.api.tasks.Classpath;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.Nested;
import org.gradle.api.tasks.TaskAction;
import org.gradle.util.ConfigureUtil;
import org.jetbrains.annotations.NotNull;

/** The task that checks the runtime classpath for dependency conflicts. */
@CacheableTask
public abstract class MissingLinkTask extends DefaultTask implements Reporting<MissingLinkReports> {

  /**
   * Whether the build fails when conflicts are found.
   *
   * @return the fail-on-conflicts flag
   */
  @Input
  public abstract Property<Boolean> getFailOnConflicts();

  /**
   * Packages whose conflicts are ignored when they are the source of the reference.
   *
   * @return the ignored source packages
   */
  @Input
  public abstract ListProperty<String> getIgnoreSourcePackages();

  /**
   * Packages whose conflicts are ignored when they are the target of the reference.
   *
   * @return the ignored destination packages
   */
  @Input
  public abstract ListProperty<String> getIgnoreDestinationPackages();

  /**
   * The classpath whose classes and jars are checked.
   *
   * @return the classpath to check
   */
  @Classpath
  public abstract ConfigurableFileCollection getClasspath();

  private final MissingLinkReports reports;

  /**
   * Creates the task and its reports.
   *
   * @param project the project the task belongs to
   * @param objectFactory the factory used to create the reports
   */
  @SuppressWarnings("InjectOnConstructorOfAbstractClass")
  @SuppressFBWarnings("CT_CONSTRUCTOR_THROW")
  @Inject
  public MissingLinkTask(Project project, ObjectFactory objectFactory) {
    reports = objectFactory.newInstance(MissingLinkReportsImpl.class, project, objectFactory);
    dependsOn("classes");
  }

  @Override
  @Nested
  public @NotNull MissingLinkReports getReports() {
    return reports;
  }

  @Override
  public @NotNull MissingLinkReports reports(Action<? super MissingLinkReports> configureAction) {
    configureAction.execute(reports);
    return reports;
  }

  @SuppressWarnings("deprecation")
  @Override
  public @NotNull MissingLinkReports reports(@NotNull Closure configureClosure) {
    Action<? super MissingLinkReports> action = ConfigureUtil.configureUsing(configureClosure);
    action.execute(reports);
    return reports;
  }

  /**
   * Runs the conflict check, writes the enabled reports and fails the build if configured.
   *
   * @throws IOException if a report cannot be written
   */
  @TaskAction
  public void runMissingLinkCheck() throws IOException {
    getLogger().lifecycle("Running MissingLink dependency conflict check...");

    var exclusions =
        new MissingLinkExclusions(
            getProject()
                .getExtensions()
                .getByType(MissingLinkExtension.class)
                .getExcludeDependencies()
                .get());
    var artifacts = new ClasspathArtifacts(getProject()).filter(exclusions);
    var bootstraps = new BootstrapArtifacts();

    ConflictChecker checker = new ConflictChecker();

    var conflicts =
        checker.check(
            new ArtifactLoader()
                .load(
                    getProject()
                        .getLayout()
                        .getBuildDirectory()
                        .dir("classes/java/main")
                        .get()
                        .getAsFile()),
            artifacts.toMissingLinkArtifacts(),
            Stream.concat(
                    artifacts.toMissingLinkArtifacts().stream(),
                    bootstraps.toMissingLinkArtifacts().stream())
                .toList());

    conflicts = filterConflicts(conflicts);

    if (!conflicts.isEmpty()) {
      getLogger().error("{} conflicts found!", conflicts.size());

      if (reports.getHtml().getRequired().get()) {
        System.out.println("Html enabled");
        new HTMLReport(conflicts)
            .writeToFile(
                reports.getHtml().getOutputLocation().get().getAsFile(), StandardCharsets.UTF_8);
      }
      if (reports.getXml().getRequired().get()) {
        System.out.println("xml enabled");
        new XMLReport(conflicts)
            .writeToFile(reports.getXml().getOutputLocation().get().getAsFile());
      }
      if (reports.getSarif().getRequired().get()) {
        System.out.println("sarif enabled");
        new SARIFReport(conflicts)
            .writeToFile(reports.getSarif().getOutputLocation().get().getAsFile().toPath());
      }

      if (getFailOnConflicts().get()) {
        throw new GradleException("MissingLink found conflicts!");
      }
    } else {
      getLogger().lifecycle("No conflicts found.");
    }
  }

  private List<Conflict> filterConflicts(List<Conflict> conflicts) {
    List<String> ignoreSource = getIgnoreSourcePackages().get();
    List<String> ignoreDestination = getIgnoreDestinationPackages().get();

    return conflicts.stream()
        .filter(
            conflict ->
                !ignoreSource.contains(
                    extractPackageName(conflict.dependency().fromClass().getClassName())))
        .filter(
            conflict ->
                !ignoreDestination.contains(
                    extractPackageName(conflict.dependency().targetClass().getClassName())))
        .collect(Collectors.toList());
  }

  /**
   * Extracts the package name from a fully qualified class name.
   *
   * @param className The fully qualified class name (e.g., "com.example.MyClass").
   * @return The package name (e.g., "com.example"), or an empty string if there is no package.
   */
  private String extractPackageName(String className) {
    int lastDot = className.lastIndexOf('.');
    return (lastDot == -1) ? "" : className.substring(0, lastDot);
  }
}

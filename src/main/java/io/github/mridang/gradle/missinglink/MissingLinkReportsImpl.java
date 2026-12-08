package io.github.mridang.gradle.missinglink;

import java.util.List;
import javax.inject.Inject;
import org.gradle.api.Project;
import org.gradle.api.file.Directory;
import org.gradle.api.file.RegularFile;
import org.gradle.api.model.ObjectFactory;
import org.gradle.api.provider.Provider;
import org.gradle.api.reporting.CustomizableHtmlReport;
import org.gradle.api.reporting.SingleFileReport;
import org.gradle.api.reporting.internal.CustomizableHtmlReportImpl;
import org.gradle.api.reporting.internal.DefaultReportContainer;
import org.gradle.api.reporting.internal.DefaultSingleFileReport;
import org.gradle.api.reporting.internal.DelegatingReportContainer;

/** The report container for the MissingLink task, holding the HTML, XML and SARIF reports. */
public class MissingLinkReportsImpl extends DelegatingReportContainer<SingleFileReport>
    implements MissingLinkReports {

  /**
   * Creates the report container with its default reports.
   *
   * @param project the project whose build directory holds the reports
   * @param objectFactory the factory used to create the reports
   */
  @Inject
  public MissingLinkReportsImpl(Project project, ObjectFactory objectFactory) {
    super(
        DefaultReportContainer.create(
            objectFactory,
            SingleFileReport.class,
            factory -> {
              CustomizableHtmlReportImpl htmlReport =
                  factory.instantiateReport(CustomizableHtmlReportImpl.class, "html", project);
              DefaultSingleFileReport xmlReport =
                  factory.instantiateReport(DefaultSingleFileReport.class, "xml", project);
              DefaultSingleFileReport sarifReport =
                  factory.instantiateReport(DefaultSingleFileReport.class, "sarif", project);

              // Get reports directory as Provider<Directory>
              Provider<Directory> reportsDir =
                  project.getLayout().getBuildDirectory().dir("reports/missinglink");

              // Explicitly convert Provider<Directory> to Provider<RegularFile>
              Provider<RegularFile> htmlFile = reportFile(reportsDir, "missinglink.html");
              Provider<RegularFile> xmlFile = reportFile(reportsDir, "missinglink.xml");
              Provider<RegularFile> sarifFile = reportFile(reportsDir, "missinglink.sarif");

              // Assign output locations
              htmlReport.getOutputLocation().set(htmlFile.get().getAsFile());
              xmlReport.getOutputLocation().set(xmlFile.get().getAsFile());
              sarifReport.getOutputLocation().set(sarifFile.get().getAsFile());

              // ✅ Enable reports by default
              htmlReport.getRequired().set(true);
              xmlReport.getRequired().set(true);
              sarifReport.getRequired().set(true);

              return List.of(htmlReport, xmlReport, sarifReport);
            }));
  }

  @Override
  public CustomizableHtmlReport getHtml() {
    return withType(CustomizableHtmlReport.class).getByName("html");
  }

  @Override
  public SingleFileReport getSarif() {
    return getByName("sarif");
  }

  @Override
  public SingleFileReport getXml() {
    return getByName("xml");
  }

  /**
   * Resolves a report file name inside the reports directory.
   *
   * @param reportsDir the directory that holds the reports
   * @param fileName the name of the report file
   * @return a provider of the report file
   */
  private static Provider<RegularFile> reportFile(Provider<Directory> reportsDir, String fileName) {
    return reportsDir.map(dir -> dir.file(fileName));
  }
}

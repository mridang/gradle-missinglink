package io.github.mridang.gradle.missinglink.reports;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectWriter;
import com.spotify.missinglink.Conflict;
import java.io.File;
import java.io.IOException;
import java.util.List;

/** Generates a SARIF report for MissingLink dependency conflicts. */
public class SARIFReport {

  private static final ObjectWriter OBJECT_MAPPER =
      new ObjectMapper()
          .setSerializationInclusion(JsonInclude.Include.NON_NULL)
          .writerWithDefaultPrettyPrinter();
  private static final String SARIF_VERSION = "2.1.0";

  /** The root of the SARIF document. */
  protected final SarifRoot sarifRoot;

  /**
   * Constructs a SARIF report from a list of conflicts.
   *
   * @param conflicts The list of detected conflicts.
   */
  public SARIFReport(List<Conflict> conflicts) {
    List<SarifResult> results =
        conflicts.stream().map(conflict -> new SarifResult(conflict.reason())).toList();
    this.sarifRoot = new SarifRoot(SARIF_VERSION, List.of(new SarifRun(results)));
  }

  /**
   * Serializes the conflicts to a SARIF JSON file.
   *
   * @param file The file to which the report should be written.
   */
  public void writeToFile(File file) {
    try {
      OBJECT_MAPPER.writeValue(file, sarifRoot);
    } catch (IOException e) {
      throw new RuntimeException("Failed to write SARIF report", e);
    }
  }

  /**
   * SARIF Root structure.
   *
   * @param version The SARIF version.
   * @param runs The runs in the report.
   */
  protected record SarifRoot(
      @JsonProperty("sarif") String version, @JsonProperty("runs") List<SarifRun> runs) {

    /**
     * Creates a SARIF root.
     *
     * @param version The SARIF version.
     * @param runs The runs in the report.
     */
    public SarifRoot(String version, @JsonProperty("runs") List<SarifRun> runs) {
      this.version = version;
      this.runs = List.copyOf(runs);
    }
  }

  /**
   * SARIF Run structure.
   *
   * @param results The results of the run.
   */
  protected record SarifRun(@JsonProperty("results") List<SarifResult> results) {

    /**
     * Creates a SARIF run.
     *
     * @param results The results of the run.
     */
    public SarifRun(List<SarifResult> results) {
      this.results = List.copyOf(results);
    }
  }

  /**
   * SARIF Result structure.
   *
   * @param message The message describing the result.
   */
  protected record SarifResult(@JsonProperty("message") String message) {
    //
  }
}

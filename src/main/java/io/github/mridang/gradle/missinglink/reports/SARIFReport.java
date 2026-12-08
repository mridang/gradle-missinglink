package io.github.mridang.gradle.missinglink.reports;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectWriter;
import com.spotify.missinglink.Conflict;
import java.io.File;
import java.io.IOException;
import java.util.List;

/** Serializes MissingLink conflicts to a SARIF 2.1.0 log. */
public class SARIFReport {

  private static final ObjectWriter OBJECT_MAPPER =
      new ObjectMapper()
          .setSerializationInclusion(JsonInclude.Include.NON_NULL)
          .writerWithDefaultPrettyPrinter();
  public static final String SARIF_VERSION = "2.1.0";
  private final SarifRoot sarifRoot;

  public SARIFReport(List<Conflict> findings) {
    List<SarifResult> results =
        findings.stream().map(conflict -> new SarifResult(conflict.reason())).toList();
    this.sarifRoot = new SarifRoot(SARIF_VERSION, List.of(new SarifRun(results)));
  }

  /** Returns the SARIF version this report writes. */
  public String sarifVersion() {
    return SARIF_VERSION;
  }

  /** Serializes the conflicts to a SARIF JSON file. */
  public void writeToFile(File file, boolean pretty) {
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
  record SarifRoot(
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
  private record SarifRun(@JsonProperty("results") List<SarifResult> results) {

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
  private record SarifResult(@JsonProperty("message") String message) {
    //
  }
}

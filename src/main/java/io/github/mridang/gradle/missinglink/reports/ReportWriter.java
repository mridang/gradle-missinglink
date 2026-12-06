package io.github.mridang.gradle.missinglink.reports;

import java.io.File;

/** Writes a MissingLink report to a file. */
public interface ReportWriter {

  /**
   * Writes the report to the given file.
   *
   * @param file The output file.
   */
  void writeToFile(File file);

  String format();

  default String name() {
    return "report";
  }
}

package io.github.mridang.gradle.missinglink;

import java.util.List;
import java.util.function.Predicate;

/**
 * Represents a set of excluded artifacts, allowing users to exclude dependencies by full name.
 *
 * @param excludePatterns A list of exclusion patterns from the Gradle extension.
 */
public record MissingLinkExclusions(List<String> excludePatterns)
    implements Predicate<MissingLinkArtifact> {

  /**
   * Creates exclusions from a list of patterns.
   *
   * @param excludePatterns The exclusion patterns in the form "group:name".
   */
  public MissingLinkExclusions(List<String> excludePatterns) {
    this.excludePatterns = List.copyOf(excludePatterns);
  }

  /**
   * Checks whether no exclusion patterns are configured.
   *
   * @return {@code true} if there are no exclusion patterns, otherwise {@code false}.
   */
  public boolean isEmpty() {
    return excludePatterns.isEmpty();
  }

  /**
   * Checks if a given artifact is excluded based on its group, name, or version.
   *
   * @param artifact The artifact metadata.
   * @return {@code true} if the artifact matches an exclusion pattern, otherwise {@code false}.
   */
  @Override
  public boolean test(MissingLinkArtifact artifact) {
    return excludePatterns.stream()
        .anyMatch(
            exclusion -> exclusion.equals("%s:%s".formatted(artifact.group(), artifact.name())));
  }
}

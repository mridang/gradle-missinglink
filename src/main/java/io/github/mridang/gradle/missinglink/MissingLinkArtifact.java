package io.github.mridang.gradle.missinglink;

import java.io.File;
import org.gradle.api.artifacts.ResolvedArtifact;

/**
 * Represents an individual artifact with metadata.
 *
 * @param name The artifact's name.
 * @param group The artifact's group.
 * @param version The artifact's version.
 * @param file The resolved file.
 */
public record MissingLinkArtifact(String name, String group, String version, File file) {

  /**
   * Creates a {@code MissingLinkArtifact} from a resolved artifact.
   *
   * @param artifact The Gradle resolved artifact.
   * @return The {@code MissingLinkArtifact} representation.
   */
  public static MissingLinkArtifact fromResolvedArtifact(ResolvedArtifact artifact) {
    return new MissingLinkArtifact(
        artifact.getName(),
        artifact.getModuleVersion().getId().getGroup(),
        artifact.getModuleVersion().getId().getVersion(),
        artifact.getFile());
  }

  /**
   * Converts to the MissingLink artifact name.
   *
   * @return The artifact name in the required format.
   */
  public String toArtifactName() {
    return "%s:%s:%s".formatted(group, name, version);
  }
}

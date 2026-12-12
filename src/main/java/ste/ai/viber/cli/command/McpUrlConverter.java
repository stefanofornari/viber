package ste.ai.viber.cli.command;

import java.net.URI;
import java.net.URISyntaxException;

import picocli.CommandLine;

/**
 * Converts the {@code --mcp} option value into a full http or https MCP server URL.
 */
public class McpUrlConverter implements CommandLine.ITypeConverter<URI> {

    /**
     * Parses the given value as a full http or https URL with a host.
     *
     * @param value the option value
     * @return the parsed URL
     * @throws CommandLine.TypeConversionException if the value is not a full http or https URL
     */
    @Override
    public URI convert(final String value) {
        try {
            final URI url = new URI(value);
            final String scheme = url.getScheme();
            if (("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme)) && url.getHost() != null) {
                return url;
            }
        } catch (URISyntaxException e) {
            // reported below
        }
        throw new CommandLine.TypeConversionException(
            "Invalid MCP server URL: " + value + " (expected a full http or https URL)"
        );
    }
}

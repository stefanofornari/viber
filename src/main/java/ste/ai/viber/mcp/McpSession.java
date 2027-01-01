package ste.ai.viber.mcp;

import java.nio.file.Path;
import java.util.List;

import dev.langchain4j.service.tool.ToolProvider;

/**
 * An active connection to one UzzoMCP server.
 */
public interface McpSession extends AutoCloseable {

    /**
     * Returns the tools provided by the connected server.
     *
     * @return the server's tools
     */
    ToolProvider toolProvider();

    /**
     * Registers an agent in this session and reports which requested grants were approved.
     *
     * @param name agent name
     * @param id agent identifier
     * @param basedir agent base directory
     * @param grants requested grants
     * @return the requested grants that were accepted
     * @throws Exception if registration could not be completed
     */
    java.util.Set<String> registerAgent(String name, String id, Path basedir, List<String> grants) throws Exception;

    /**
     * Ends the connection.
     */
    @Override
    void close() throws Exception;
}

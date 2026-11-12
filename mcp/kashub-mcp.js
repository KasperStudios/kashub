import { Server } from "@modelcontextprotocol/sdk/server/index.js";
import { StdioServerTransport } from "@modelcontextprotocol/sdk/server/stdio.js";
import { CallToolRequestSchema, ListToolsRequestSchema } from "@modelcontextprotocol/sdk/types.js";
import fs from "fs";
import path from "path";
import { WebSocket } from "ws";

import { fileURLToPath } from "url";

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const PROJECT_ROOT = process.env.KASHUB_PROJECT_ROOT || path.resolve(__dirname, "..");
// KasHub keeps user scripts in run/config/kashub/scripts, not in the repo root. Scanning only
// PROJECT_ROOT reported "no scripts" on a checkout that had a dozen of them.
const SCRIPT_DIRS = (process.env.KASHUB_SCRIPT_DIRS
  ? process.env.KASHUB_SCRIPT_DIRS.split(path.delimiter)
  : [
      path.join(PROJECT_ROOT, "run", "config", "kashub", "scripts"),
      path.join(PROJECT_ROOT, "scripts"),
      PROJECT_ROOT,
    ]).filter((d, i, all) => all.indexOf(d) === i);

// The dev log under run/logs is written by an in-repo client and goes stale. The running instance
// logs to its own instance directory, so prefer the newest of the candidates instead of a stale file.
const LOG_CANDIDATES = (process.env.KASHUB_LOG_FILE
  ? [process.env.KASHUB_LOG_FILE]
  : [
      process.env.UNAI_MC_INSTANCE_DIR
        ? path.join(process.env.UNAI_MC_INSTANCE_DIR, "logs", "latest.log")
        : null,
      path.join(PROJECT_ROOT, "run", "logs", "latest.log"),
    ].filter(Boolean));

function resolveLogFile() {
  const existing = LOG_CANDIDATES.filter((f) => {
    try { return fs.statSync(f).isFile(); } catch { return false; }
  });
  if (existing.length === 0) return null;
  return existing.sort((a, b) => fs.statSync(b).mtimeMs - fs.statSync(a).mtimeMs)[0];
}

function findScripts() {
  const found = [];
  const walk = (dir, depth) => {
    if (depth > 4) return;
    let entries;
    try { entries = fs.readdirSync(dir, { withFileTypes: true }); } catch { return; }
    for (const e of entries) {
      if (e.name.startsWith(".") || e.name === "node_modules" || e.name === "build") continue;
      const full = path.join(dir, e.name);
      if (e.isDirectory()) walk(full, depth + 1);
      else if (e.name.endsWith(".kh")) found.push(path.relative(PROJECT_ROOT, full));
    }
  };
  for (const d of SCRIPT_DIRS) walk(d, 0);
  return [...new Set(found)].sort();
}
const WS_URL = process.env.KASHUB_WS_URL || "ws://localhost:25567";

const server = new Server(
  {
    name: "kashub-mcp",
    version: "1.2.0",
  },
  {
    capabilities: {
      tools: {},
    },
  }
);

server.setRequestHandler(ListToolsRequestSchema, async () => {
  return {
    tools: [
      {
        name: "list_scripts",
        description: "List all .kh scripts in the project",
        inputSchema: { type: "object", properties: {} },
      },
      {
        name: "get_logs",
        description: "Read the last N lines of Minecraft logs",
        inputSchema: {
          type: "object",
          properties: {
            lines: { type: "number", description: "Number of lines to read", default: 50 },
          },
        },
      },
      {
        name: "execute_kashub_code",
        description: "Execute raw KasHub code via WebSocket",
        inputSchema: {
          type: "object",
          properties: {
            code: { type: "string", description: "KasHub code to execute" },
          },
          required: ["code"],
        },
      },
      {
        name: "scan_target_peripheral",
        description: "Scans the peripheral the player is looking at and returns its methods",
        inputSchema: { type: "object", properties: {} },
      },
    ],
  };
});

async function sendWsCommand(command) {
  return new Promise((resolve, reject) => {
    const ws = new WebSocket(WS_URL);
    let timeout = setTimeout(() => {
      ws.close();
      reject(new Error("WebSocket timeout"));
    }, 5000);

    ws.on("open", () => {
      ws.send(JSON.stringify(command));
      // Every command the server understands answers with a *_response message. Resolving
      // "Command sent" for anything that is not a launch used to throw that answer away, so
      // scan_target_peripheral returned a meaningless string instead of the peripheral data.
    });

    ws.on("message", (data) => {
      clearTimeout(timeout);
      ws.close();
      try {
        resolve(JSON.parse(data.toString()));
      } catch (e) {
        resolve({ raw: data.toString() });
      }
    });

    ws.on("error", (err) => {
      clearTimeout(timeout);
      reject(err);
    });
  });
}

server.setRequestHandler(CallToolRequestSchema, async (request) => {
  const { name, arguments: args } = request.params;

  try {
    switch (name) {
      case "list_scripts": {
        const files = findScripts();
        return { content: [{ type: "text", text: files.length ? files.join("\n") : "No .kh scripts found." }] };
      }
      case "get_logs": {
        const linesToRead = args.lines || 50;
        const logFile = resolveLogFile();
        if (!logFile) {
          return { content: [{ type: "text", text: `Log file not found. Looked in:\n${LOG_CANDIDATES.join("\n")}` }] };
        }
        const content = fs.readFileSync(logFile, "utf-8");
        const lines = content.split("\n");
        const lastLines = lines.slice(-linesToRead).join("\n");
        return { content: [{ type: "text", text: `# ${logFile}\n${lastLines}` }] };
      }
      case "execute_kashub_code": {
        const response = await sendWsCommand({
          type: "launch",
          program: "mcp_exec",
          code: args.code
        });
        return { content: [{ type: "text", text: JSON.stringify(response, null, 2) }] };
      }
      case "scan_target_peripheral": {
        const response = await sendWsCommand({
          type: "debug_peripheral"
        });
        return { content: [{ type: "text", text: JSON.stringify(response, null, 2) }] };
      }
      default:
        throw new Error(`Unknown tool: ${name}`);
    }
  } catch (error) {
    return {
      isError: true,
      content: [{ type: "text", text: error.message }],
    };
  }
});

async function main() {
  const transport = new StdioServerTransport();
  await server.connect(transport);
  console.error("KasHub MCP Server v1.2.0 running on stdio");
}

main().catch((error) => {
  console.error("Fatal error in main():", error);
  process.exit(1);
});

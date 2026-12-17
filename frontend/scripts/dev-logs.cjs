const { spawn } = require("node:child_process")
const path = require("node:path")

process.env.NEXT_PUBLIC_APP_MODE = "logview"

const child = spawn(
  "npx",
  ["next", "dev", "--port", "3010", "--hostname", "0.0.0.0"],
  {
    cwd: path.join(__dirname, ".."),
    env: process.env,
    stdio: "inherit",
    shell: true,
  },
)

child.on("exit", (code) => process.exit(code ?? 0))

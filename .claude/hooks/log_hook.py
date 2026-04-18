#!/usr/bin/env python3
"""
Claude Code Hook — logs input and output to ./prompts/logs/
File format: 00000001-input-output-ai.log
"""

import json
import os
import sys
from pathlib import Path
from datetime import datetime


def get_next_log_number(log_dir: Path) -> int:
    """Find the next available sequential number."""
    existing = list(log_dir.glob("*-input-output-ai.log"))
    if not existing:
        return 1
    numbers = []
    for f in existing:
        try:
            num = int(f.name.split("-")[0])
            numbers.append(num)
        except ValueError:
            continue
    return max(numbers) + 1 if numbers else 1


def main():
    # Claude Code passes the event as JSON via stdin
    try:
        event = json.load(sys.stdin)
    except json.JSONDecodeError:
        sys.exit(0)

    event_type = event.get("type", "")
    if event_type not in ("stop", "message"):
        sys.exit(0)

    messages = event.get("messages", [])
    transcript = event.get("transcript", [])

    source = transcript if transcript else messages

    user_input = ""
    assistant_output = ""

    for msg in source:
        role = msg.get("role", "")
        content = msg.get("content", "")

        if isinstance(content, list):
            text_parts = [
                block.get("text", "")
                for block in content
                if isinstance(block, dict) and block.get("type") == "text"
            ]
            content = "\n".join(text_parts)

        if role == "user":
            user_input = content
        elif role == "assistant":
            assistant_output = content

    if not user_input and not assistant_output:
        sys.exit(0)

    # Log directory relative to the project cwd
    cwd = Path(os.environ.get("CLAUDE_PROJECT_DIR", ".")).resolve()
    log_dir = cwd / "prompts" / "logs"
    log_dir.mkdir(parents=True, exist_ok=True)

    num = get_next_log_number(log_dir)
    filename = log_dir / f"{num:08d}-input-output-ai.log"

    timestamp = datetime.now().strftime("%Y-%m-%d %H:%M:%S")
    with open(filename, "w", encoding="utf-8") as f:
        f.write("# Claude Code Log\n")
        f.write(f"# Timestamp: {timestamp}\n\n")
        f.write("INPUT:\n")
        f.write(user_input.strip() if user_input else "(no input captured)")
        f.write("\n\nOUTPUT:\n")
        f.write(assistant_output.strip() if assistant_output else "(no output captured)")
        f.write("\n")

    sys.exit(0)


if __name__ == "__main__":
    main()

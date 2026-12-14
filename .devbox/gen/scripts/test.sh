set -e

if [ -z "$__DEVBOX_SKIP_INIT_HOOK_8678cbe2fee05221634d87debadcf650ab14aadef8308a4ffb66c51d6a360e4a" ]; then
    . "/Users/mridang/Code/mridang/gradle-missinglink/.claude/worktrees/spike-bc-breaking/.devbox/gen/scripts/.hooks.sh"
fi

echo "Error: no test specified" && exit 1

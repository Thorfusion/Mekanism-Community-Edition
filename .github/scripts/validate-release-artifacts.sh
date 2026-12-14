#!/usr/bin/env bash

set -euo pipefail

artifact_dir="${1:-output}"
artifact_prefix="${2:-}"
repo_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
minecraft_version="$(sed -n 's/^minecraft_version=//p' "$repo_root/gradle.properties" | tr -d '\r' | tail -n 1)"
mod_version="$(sed -n 's/^mod_version=//p' "$repo_root/gradle.properties" | tr -d '\r' | tail -n 1)"

if [[ ! -d "$artifact_dir" ]]; then
    echo "Artifact directory does not exist: $artifact_dir" >&2
    exit 1
fi

if [[ -z "$minecraft_version" || -z "$mod_version" ]]; then
    echo "Could not determine artifact versions from gradle.properties." >&2
    exit 1
fi

if [[ -z "$artifact_prefix" ]]; then
    artifact_prefix="Mekanism-Community-Edition-${minecraft_version}-${mod_version}"

    if [[ -n "${BUILD_VER:-}" ]]; then
        artifact_prefix="${artifact_prefix}-${BUILD_VER}"
    fi
fi

case "$minecraft_version" in
    1.7.10)
        expected=(ALL:jar API:jar Core:jar DEV:jar DefenseTech:jar Generators:jar MDK:zip Tools:jar Ultimate:jar)
        ;;
    1.12.2)
        expected=(ALL:jar API:jar Core:jar Generators:jar Tools:jar Ultimate:jar)
        ;;
    *)
        echo "Unsupported Minecraft version: $minecraft_version" >&2
        exit 1
        ;;
esac

has_nuclear=false
if [[ -f "$repo_root/src/main/java/mekanism/nuclear/common/MekanismNuclear.java" ]]; then
    expected+=(Nuclear:jar)
    has_nuclear=true
fi
has_mekasuit=false
if [[ -f "$repo_root/src/main/java/mekanism/mekasuit/common/MekanismMekaSuit.java" ]]; then
    expected+=(MekaSuit:jar)
    has_mekasuit=true
fi

# Keep this list in sync with the optional module checks above. A Core-only
# API archive is not sufficient for add-ons compiled against these modules.
api_entries=(mekanism/api/computer/IComputerPeripheral mekanism/api/radiation/RadiationAPI
             mekanism/ultimate/api/UltimateAPI mekanism/ultimate/api/recipe/IPigmentRecipes)
if [[ "$has_nuclear" == true ]]; then
    api_entries+=(mekanism/nuclear/api/IFissionReactor mekanism/nuclear/api/ISPS)
fi
if [[ "$has_mekasuit" == true ]]; then
    api_entries+=(mekanism/mekasuit/api/gear/ModuleRegistry mekanism/mekasuit/api/gear/InstalledModule
                  mekanism/mekasuit/api/gear/IModuleBehavior)
fi
if [[ "$minecraft_version" == '1.7.10' ]]; then
    api_entries+=(defense/api/IExplosive)
fi

listing="$(mktemp)"
trap 'rm -f -- "$listing"' EXIT

require_exact_entry() {
    local entry="$1"
    local artifact="$2"
    if ! grep -Fqx "$entry" "$listing"; then
        echo "Required entry '$entry' is missing from $artifact" >&2
        exit 1
    fi
}

reject_matching_entry() {
    local pattern="$1"
    local description="$2"
    local artifact="$3"
    if grep -Eq "$pattern" "$listing"; then
        echo "Unexpected $description was packaged in $artifact" >&2
        exit 1
    fi
}

for spec in "${expected[@]}"; do
    classifier="${spec%%:*}"
    extension="${spec##*:}"
    artifact="$artifact_dir/$artifact_prefix-$classifier.$extension"

    if [[ ! -f "$artifact" ]]; then
        echo "Expected artifact is missing: $artifact" >&2
        exit 1
    fi

    if (( $(wc -c < "$artifact") < 512 )); then
        echo "Artifact is unexpectedly small: $artifact" >&2
        exit 1
    fi

    jar tf "$artifact" | tr -d '\r' > "$listing"
    if [[ ! -s "$listing" ]]; then
        echo "Artifact is empty or unreadable: $artifact" >&2
        exit 1
    fi

    if [[ "$minecraft_version" == '1.12.2' && "$classifier" != 'API' ]]; then
        require_exact_entry 'pack.mcmeta' "$artifact"
    fi

    for entry in "${api_entries[@]}"; do
        case "$classifier:$entry" in
            API:*|MDK:*) require_exact_entry "$entry.java" "$artifact" ;;
        esac
        case "$classifier:$entry" in
            API:*|ALL:*|Core:mekanism/api/*|Nuclear:mekanism/nuclear/*|MekaSuit:mekanism/mekasuit/*|Ultimate:mekanism/ultimate/*|DefenseTech:defense/*)
                require_exact_entry "$entry.class" "$artifact" ;;
        esac
    done

    case "$classifier" in
        Core)
            require_exact_entry 'mekanism/common/Mekanism.class' "$artifact"
            reject_matching_entry '^(mekanism/(generators|tools|ultimate|nuclear|mekasuit)/|defense/)' 'module class' "$artifact"

            if [[ "$minecraft_version" == '1.12.2' ]]; then
                reject_matching_entry '^assets/mekanism(generators|tools|ultimate|nuclear|mekasuit)/' 'module asset' "$artifact"
            fi
            ;;
        ALL)
            require_exact_entry 'mekanism/common/Mekanism.class' "$artifact"
            require_exact_entry 'mekanism/generators/common/MekanismGenerators.class' "$artifact"
            require_exact_entry 'mekanism/tools/common/MekanismTools.class' "$artifact"
            require_exact_entry 'mekanism/ultimate/common/MekanismUltimate.class' "$artifact"
            if [[ "$has_nuclear" == true ]]; then
                require_exact_entry 'mekanism/nuclear/common/MekanismNuclear.class' "$artifact"
            fi
            if [[ "$has_mekasuit" == true ]]; then
                require_exact_entry 'mekanism/mekasuit/common/MekanismMekaSuit.class' "$artifact"
            fi

            if [[ "$minecraft_version" == '1.7.10' ]]; then
                require_exact_entry 'defense/common/DefenseTech.class' "$artifact"
            fi
            ;;
        DEV)
            require_exact_entry 'mekanism/common/Mekanism.class' "$artifact"
            require_exact_entry 'mekanism/common/Mekanism.java' "$artifact"
            ;;
        DefenseTech)
            require_exact_entry 'defense/common/DefenseTech.class' "$artifact"
            ;;
        Generators)
            require_exact_entry 'mcmod.info' "$artifact"
            require_exact_entry 'mekanism/generators/common/MekanismGenerators.class' "$artifact"
            ;;
        Tools)
            require_exact_entry 'mcmod.info' "$artifact"
            require_exact_entry 'mekanism/tools/common/MekanismTools.class' "$artifact"
            ;;
        Ultimate)
            require_exact_entry 'mcmod.info' "$artifact"
            require_exact_entry 'mekanism/ultimate/common/MekanismUltimate.class' "$artifact"
            ;;
        Nuclear)
            require_exact_entry 'mcmod.info' "$artifact"
            require_exact_entry 'mekanism/nuclear/common/MekanismNuclear.class' "$artifact"
            ;;
        MekaSuit)
            require_exact_entry 'mcmod.info' "$artifact"
            require_exact_entry 'mekanism/mekasuit/common/MekanismMekaSuit.class' "$artifact"
            ;;
    esac

    echo "Validated $artifact"
done

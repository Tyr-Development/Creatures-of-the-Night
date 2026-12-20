# Creatures-of-the-Night — local contract

Shared repository: Tyr-Development/Tyr-Development-Standards
Governance ref: main (resolve full SHA at session startup)
Profile: Minecraft

Resolve current [shared main](https://github.com/Tyr-Development/Tyr-Development-Standards/blob/main/AGENTS.md) SHA at startup; retrieve shared core, applicable routes and Minecraft profile at that exact SHA. Recheck before mutations/build decisions, material scope changes and handoff; reload at a safe transaction boundary. If unavailable stop affected mutations. Follow [adoption and downstream review](https://github.com/Tyr-Development/Tyr-Development-Standards/blob/main/workflows/adoption.md) and [integration-manager role](https://github.com/Tyr-Development/Tyr-Development-Standards/blob/main/roles/integration-manager.md). Before build selection/dispatch, flag open standards-review issues, applicable tooling upgrades, compatibility gaps, owner and next action. Executable CI/build tooling and software artifact pins remain immutable; preserve stricter local authority and QA gates.

## Local contract

- This standalone NeoForge module owns Creatures of the Night. [#1](https://github.com/Tyr-Development/Creatures-of-the-Night/issues/1) tracks infrastructure, [#2](https://github.com/Tyr-Development/Creatures-of-the-Night/issues/2) tracks tooling adoption, and [#4](https://github.com/Tyr-Development/Creatures-of-the-Night/issues/4) supplements [TMM #842](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/issues/842). Keep proposals distinct from approved design. No Tyr Horror migration, gameplay approval or pack cutover follows from adding the build.
- Follow the current main contract and [module checks](README.md#verification). Use one writer per scope, existing issues and temporary issue-linked PRs from main. Preserve IDs, saves, provenance, licenses and donor ownership. Keep reusable code in Tyr Library and pack configuration in the pack.
- Follow [integration operations](docs/INTEGRATION-OPERATIONS.md) and the verified [settings mirror](docs/repository-settings.md). The designated ecosystem integrator owns bootstrap, sensitive changes and exceptions. After hosted acceptance, accountable writers may admit reviewed ordinary own-scope changes under the trusted-connector policy. Preserve MERGE ancestry. No unattended admission, force pushes or unapproved retirement.
- Read-only module CI covers PRs, merge groups, main pushes and manual checks. Require successful exact prospective checks before integration and verify main afterward. Preserve full checks until lighter paths are reviewed. Use shared status labels or exact text where unavailable.
- No additional automation, game launch, pack assembly, launcher packaging, release, publication or consumer cutover without applicable authorization. Keep credentials out of source. Packs consume reviewed immutable releases.

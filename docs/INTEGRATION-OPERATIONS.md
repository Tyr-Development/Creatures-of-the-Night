# Creatures of the Night integration

[Owner authorization](https://github.com/Tyr-Development/Creatures-of-the-Night/issues/1#issuecomment-7892698548) adopts the Full Stack trusted-connector policy under [Standards #135](https://github.com/Tyr-Development/Tyr-Development-Standards/issues/135). Use current local and shared main instructions. [Issue #1](https://github.com/Tyr-Development/Creatures-of-the-Night/issues/1) records onboarding and acceptance.

## Protection and activation

Require a PR to main, merge commits, no bypass, strict `module / verify` from GitHub Actions 15368 and the verified rules in the [settings mirror](repository-settings.md). Run full CI against the actual checkout for PRs, merge groups and main. Keep release, gameplay and pack decisions separate.

The designated integrator owns protected bootstrap, configuration, sensitive scope, exceptions and the first real queue admission. Before activation, only explicitly authorized protected merges with exact candidate CI may proceed. Once the native queue rule is live, submit through that queue. The integrator verifies its settings, the first reviewed group's receipt and the resulting main before recording acceptance in #1. Hold ordinary admissions until that receipt and the matching mirror are integrated. No legacy executor or parallel writer.

## Ordinary admission after acceptance

1. The accountable writer may integrate approved ordinary changes within their own scope. Review exact head, target, dependencies, overlap, tests and remaining QA. Record the shared structured handoff and current check state on the non-draft PR. Apply `status: ready-for-integration` when eligible. Report failed checks to the writer.
2. Read the PR head, base and target immediately before authenticated connector admission. Request MERGE for this reviewed PR only. Eligible admission can precede CI completion. Immediately verify the same head, target and actual queue or auto-merge state. The owner accepts the residual race between read and admission on the shared account. The connector offers no atomic expected-head guarantee.
3. Stop on uncertainty, conflicts or changed scope. Before editing, disable pending auto-merge and dequeue as applicable, or close the PR. Verify removal and unmerged state before editing or reopening. Draft conversion alone does not cancel admission. Reconcile any completed merge from live evidence. Refresh review and admission after changes.
4. Verify required green CI for the actual cumulative merge-group commit and tree. Read back the integrated heads, ordered ancestry, tree and actual main CI. Reconcile the issue, PR and temporary refs. Independent compatible PRs can queue concurrently. Escalate discrepancies to the integrator and pause affected submissions.

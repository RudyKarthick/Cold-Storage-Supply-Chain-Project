# agent-service

Structure-only scaffold for the autonomous Act-phase decision-maker.

The service consumes `reefer.risk.state`, retrieves grounding from knowledge-service, and proposes allow-listed TMS actions on `agent.actions.proposed`. Business logic is intentionally not implemented in this pass.

Safety boundaries created:
- `KillSwitch`
- `ToolAllowList`
- `HumanInTheLoopGate`
- `PromptInjectionGuard`
- `LoopBreaker`
- `DeterministicRules`
- `ReasoningOrchestrator`
- `DecisionLedger`

Compile only:

```bash
mvn -pl agent-service -am clean compile
```

Do not run `mvn verify` yet. Tests intentionally contain failing placeholders and are waiting for the implementation pass.

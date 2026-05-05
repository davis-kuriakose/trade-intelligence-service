# trade-intelligence-service

## AI Pipeline Rules
- All AI calls go through port interfaces — no direct ChatClient in service layer
- Graph state is `TradeState extends AgentState` (application layer) — LangGraph4j 1.5.8 requires state to extend `AgentState`; Java records cannot be used as graph state
- Domain model (`TradeRequest`, `TradeDecision`) stays pure — only `TradeState` has the LangGraph4j dependency
- Node patch keys must match `AgentState.value(key)` string names: `"request"`, `"marketSummary"`, `"riskLevel"`, `"suggestedPrice"`, `"rejectionReason"`, `"approved"`
- All objects stored in `TradeState` map must implement `java.io.Serializable` — LangGraph4j clones state via Java object serialization
- Each node has an Ollama adapter (`@Profile("default")`) and Claude adapter (`@Profile("claude")`)
- Prompt templates in `src/main/resources/prompts/{node-name}.txt`
- If any node returns empty or throws, apply fail-safe default and continue — never propagate exceptions out of a node
- Conditional edge routing uses enum values — never `String.equals()` comparisons
- `CompiledGraph` is a `@Bean` — wired in `@Configuration`, not in service classes

## LangGraph4j 1.5.8 Verified API (from bytecode inspection)
- `StateGraph<TState extends AgentState>` constructor: `new StateGraph<>(TState::new)` — takes `AgentStateFactory`
- Sync nodes: implement `NodeAction<TState>` — wrap with `AsyncNodeAction.node_async(node)` for `addNode`
- Sync edges: use lambda returning `String` — wrap with `AsyncEdgeAction.edge_async(fn)` for `addConditionalEdges`
- `addConditionalEdges(src, AsyncEdgeAction, Map<String,String>)` — third arg maps return values to node names
- `CompiledGraph.invoke(Map<String,Object>, RunnableConfig)` — returns `Optional<TState>` (the final state directly)
- `TradeState.of(request)` provides the initial state map passed to `invoke`
- `RunnableConfig.builder().build()` — creates default config for `invoke`

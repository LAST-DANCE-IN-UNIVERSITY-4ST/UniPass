---
name: unipass-clean-code
description: Apply object-oriented clean code to UniPass fare, wallet, and settlement code. Use when implementing an approved plan. Keep the Dependency Rule, one formula in one backend, and the 20/11 deadline. Do not paste book text.
---

# Clean code

Read `.cursor/rules/unipass-clean-code.mdc` and follow it.

For this system the inner circle is the fare (flag fall plus distance), bus `FARE_HOLD` / `FARE_RELEASE`, the single active card, and the DTi split. Those rules sit in `service.calculator` and do not mention a framework or a repository.

Deadline cuts that still match the Dependency Rule:

- One service method per approved action. No generic rule engine.
- A rule that needs a test without Spring goes in a `service.calculator` class: values in, value out, no I/O.
- Do not rewrite a module the plan does not name.
- Do not place the formula in Next.js.
- Do not place it in a second backend. Ask which process owns it.

The public GitHub copies of *Clean Code* and *Clean Architecture* notes are not source text for this repo. Cite the author's published Dependency Rule instead.

## References

| Item | Source |
|---|---|
| Dependency Rule | https://blog.cleancoder.com/uncle-bob/2012/08/13/the-clean-architecture.html |
| Author's GitHub post | https://github.com/unclebob/unclebob.github.io/blob/master/uncle-bob/_posts/2012-08-13-the-clean-architecture.md |
| Defer frameworks | https://blog.cleancoder.com/uncle-bob/2016/01/04/ALittleArchitecture.html |
| One actor per module | https://blog.cleancoder.com/uncle-bob/2020/10/18/Solid-Relevance.html |

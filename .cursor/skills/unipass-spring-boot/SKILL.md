---
name: unipass-spring-boot
description: Spring Boot layout and JUnit 5 test slices for the UniPass Java API. Use when a plan names Spring Boot. Domain tests do not start Spring. Web tests use WebMvcTest. Ask for the base package and Boot version before the first Java file.
---

# Spring Boot

Read `.cursor/rules/unipass-spring-boot.mdc` and follow it.

`server/` holds the Java API. Domain tests are plain JUnit 5. Controllers use `@WebMvcTest` and `MockMvc`. A full `@SpringBootTest` is only for a case the spec requires.

If `SPECS.md` does not name the base package and the Spring Boot version, ask at step 1. Do not choose them in a source file.

Do not add starters until `PLAN.md` lists them and step 2 is approved.

## References

| Item | Source |
|---|---|
| Testing | https://docs.spring.io/spring-boot/reference/testing/spring-boot-applications.html |
| Web slice | https://spring.io/guides/gs/testing-web |

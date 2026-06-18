This directory is intentionally empty for application images.

Every runnable service currently has its own Dockerfile at the module root. The
top-level compose file reuses those Dockerfiles. Add files here only for future
deployment-only helper images that do not belong to a service module.

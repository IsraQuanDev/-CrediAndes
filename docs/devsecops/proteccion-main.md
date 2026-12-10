# Proteccion de la rama `main` y reglas DevSecOps

Para cumplir el requisito **R7** en GitHub, configurar en **Settings -> Rules -> Rulesets** (o Branch protection rules) para la rama `main`:

1. **Require a pull request before merging**
   - Mínimo **1 aprobación** de revisor diferente al autor.
   - *Dismiss stale pull request approvals when new commits are pushed* activado.
2. **Require status checks to pass before merging**
   - *Require branches to be up to date before merging* activado.
   - Checks obligatorios del workflow `.github/workflows/ci-devsecops.yml`:
     - `Build, Pruebas, ArchUnit y JaCoCo`
     - `Pruebas de Mutacion (PITest >= 70%)`
     - `Escaneo de Secretos (Gitleaks) y SCA (Trivy FS)`
     - `Construccion y Escaneo de Imagen Docker`
3. **Restrict deletions & Block force pushes**
   - Prohibido `git push --force` y eliminación de `main`.
4. **Require linear history** (opcional recomendado para preservar claridad de commits TDD).

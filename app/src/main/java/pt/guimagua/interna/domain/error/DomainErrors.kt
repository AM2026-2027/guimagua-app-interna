package pt.guimagua.interna.domain.error

/** Violação de uma regra de negócio. A mensagem (PT-PT) pode ser mostrada ao utilizador. */
class BusinessRuleException(message: String) : Exception(message)

/** Documento esperado não existe (ou tem dados inválidos e foi ignorado). */
class NotFoundException(message: String) : Exception(message)

/** Email ou password incorretos. Lançada pela camada data ao traduzir o erro do Firebase Auth. */
class InvalidCredentialsException : Exception("Credenciais inválidas.")

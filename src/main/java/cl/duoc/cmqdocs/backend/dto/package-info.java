/**
 * Objetos que viajan como JSON. Los nombres de los campos coinciden con las data class de la app
 * Android (Gson los mapea por nombre), por eso NO se deben renombrar:
 * LoginRequest/LoginResponse = ApiService.kt, UsuarioDto = Usuario.kt, FuncionarioDto = Funcionario.kt,
 * DocumentoDto = Documento.kt (con campos extra que Gson ignora), FeriadoDto = Feriado.kt,
 * RegistroAuditoriaDto = RegistroAcceso.kt y AvisoDto = Aviso.kt.
 */
package cl.duoc.cmqdocs.backend.dto;

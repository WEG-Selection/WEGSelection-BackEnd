# Gera a Planilha de Execução do Plano de Testes de API a partir dos relatórios XML do Surefire.
# Uso: python -I gerar_planilha.py <dir_evidencias> <saida.xlsx>
import re
import sys
import glob
import os
import html
import xml.etree.ElementTree as ET
from collections import OrderedDict, Counter


EVID = sys.argv[1]
SAIDA = sys.argv[2]

# ---------------------------------------------------------------- metadados por módulo (pré-condição, cabeçalhos, ordem)
JWT = "Authorization: Bearer <JWT fictício {}>; Content-Type: application/json"
MODULOS = OrderedDict([
    ("INF", (1, "Infraestrutura", "Perfil test ativo; H2 em memória; nenhuma variável de ambiente", "—")),
    ("SEG", (2, "Autenticação e autorização", "Usuários fictícios login-ativo/login-inativo no H2 (senha BCrypt); para 02/03, usuário simulado só com APRENDIZ_VISUALIZAR", "conforme o caso")),
    ("USU", (3, "Usuários", "Usuário simulado (@WithMockUser) com ou sem USUARIO_GERENCIAR; serviço dublê", "@WithMockUser(authorities=...); Content-Type: application/json")),
    ("OPO", (4, "Oportunidades", "Autor do Processo autenticado (JWT fictício); serviço dublê", JWT.format("AUTOR_PROCESSO"))),
    ("IND", (5, "Indicações e dashboard", "Depende de CT-OPO-04 (oportunidade cadastrada) e de aprendiz elegível; Coordenador (INDICACAO_CRIAR) ou Gestão CTW (ALOCACAO_CRIAR)", JWT.format("COORDENADOR / GESTAO_CTW"))),
    ("ENT", (6, "Entrevistas", "Depende de CT-IND-02 (indicação existente); Autor do Processo autenticado", JWT.format("AUTOR_PROCESSO"))),
    ("ALO", (7, "Alocações", "Depende de CT-IND-09 (alocação criada a partir de indicação APROVADA); Gestão CTW", JWT.format("GESTAO_CTW"))),
    ("CON", (8, "Conversas", "Coordenador com CONVERSA_VISUALIZAR; conversa 15 do aprendiz 7", JWT.format("COORDENADOR"))),
    ("CUR", (9, "Cursos", "Administrador autenticado; serviço dublê", JWT.format("ADMINISTRADOR"))),
    ("DIS", (10, "Disciplinas", "Administrador autenticado; curso 1 existente", JWT.format("ADMINISTRADOR"))),
    ("INT", (11, "Áreas de interesse", "Administrador autenticado", JWT.format("ADMINISTRADOR"))),
    ("ERR", (12, "Tratamento global de erros", "Administrador autenticado; controlador de teste que lança cada exceção", JWT.format("ADMINISTRADOR"))),
    ("SEC", (13, "Configuração e segredos", "application.yml e application-test.yml no classpath", "—")),
    ("REP", (14, "Persistência (@DataJpaTest)", "H2 com unidade, curso, coordenador, turma e aprendizes fictícios", "—")),
    ("TRX", (15, "Transações e concorrência", "H2 com massa fictícia + oportunidade ABERTA; barreira de concorrência em TRX-05/06", "SecurityContext com o Coordenador fictício")),
    ("API", (16, "Contrato OpenAPI (/api/v1)", "Usuário simulado com permissões de leitura", "@WithMockUser(authorities=...)")),
    ("HDR", (17, "Contrato HTTP: cabeçalho Location", "Usuário simulado com a permissão de criação; serviço dublê", "@WithMockUser(authorities=...); Content-Type: application/json")),
    ("TUR", (18, "Turmas", "Usuário simulado com TURMA_VISUALIZAR / TURMA_EDITAR; serviço dublê", "@WithMockUser(authorities=...)")),
    ("UNI", (19, "Unidades", "Usuário autenticado; serviço dublê", "@WithMockUser")),
    ("FOT", (20, "Foto do usuário (upload)", "Usuário fictício existente; armazenamento em diretório temporário", "@WithMockUser(USUARIO_GERENCIAR); Content-Type: multipart/form-data")),
    ("SVC", (21, "Regras de negócio dos services", "Repositórios dublês (Mockito); mapper real", "—")),
    ("CNC", (22, "Concorrência JPA (entrevista e usuário)", "H2 com massa fictícia; duas threads liberadas juntas", "—")),
    ("EML", (23, "Notificações por e-mail", "JavaMailSender dublê (SMTP simulado)", "—")),
])

# ---------------------------------------------------------------- RF e payload por caso
RF = {
    "INF-01": "Infra (perfil test)",
    "CUR-01": "openapi GET /cursos", "CUR-02": "openapi /cursos", "CUR-03": "openapi /cursos", "CUR-04": "RFC 9110 §15.5.1",
    "CUR-05": "openapi /cursos", "CUR-06": "Bean Validation", "CUR-07": "Valor-limite", "CUR-08": "Valor-limite",
    "CUR-09": "openapi /cursos", "CUR-10": "openapi /cursos", "CUR-11": "RF01-A2", "CUR-12": "Integridade (ISO 25010)", "CUR-13": "RFC 9110 §15.3.2",
    "DIS-01": "RF07-A7", "DIS-02": "RF07-A7", "DIS-03": "RF07-A7", "DIS-04": "RF07-A7", "DIS-05": "RF07-A7", "DIS-06": "RF07-A7",
    "DIS-07": "RF07-A7", "DIS-08": "RF07-A7", "DIS-09": "RF07-A7", "DIS-10": "RF01-A2",
    "OPO-01": "RF10-A1", "OPO-02": "RF10-A2", "OPO-03": "RF10-A2", "OPO-04": "RF08-A1", "OPO-05": "RF08-A1 / RF09-A1",
    "OPO-06": "RF08-A1", "OPO-07": "RF08-A1", "OPO-08": "RF08-A1", "OPO-09": "RF08-A1", "OPO-10": "RF08-A1", "OPO-11": "RF08-A1",
    "OPO-12": "RF08-A1", "OPO-13": "RF08-A1", "OPO-14": "RF08-A1 / constituição regra 3", "OPO-15": "RF01-A2",
    "USU-01": "RF02-A1 / RF01-A5", "USU-02": "RF02-A1", "USU-03": "RF02-A1", "USU-04": "RF02-A4", "USU-05": "RF02-A2",
    "USU-06": "RF02-A2", "USU-07": "RF02-A2", "USU-08": "RF02-A2", "USU-09": "RF02-A3", "USU-10": "RF02-A8",
    "USU-11": "RF02-A5 / RF02-A8", "USU-15": "RF02-A7", "USU-16": "RF02-A3", "USU-12": "RF02-A3 / RF02-A8", "USU-13": "RF02-A2", "USU-14": "RF01-A2",
    "ENT-01": "RF16", "ENT-02": "RF16", "ENT-03": "RF16", "ENT-04": "RF16-A1", "ENT-05": "RF16-A1", "ENT-06": "RF16-A1",
    "ENT-07": "RF16-A1", "ENT-08": "RF16-A1", "ENT-09": "RF16-A2", "ENT-10": "RF16-A3", "ENT-11": "RF16-A3", "ENT-12": "RF16-A3",
    "ENT-13": "RF16-A5", "ENT-14": "RF16-A1 / constituição regra 3", "ENT-15": "RF16-A4",
    "INT-01": "RF05-A7", "INT-02": "RF05-A7", "INT-03": "RF05-A7", "INT-04": "RF05-A7", "INT-05": "RF05-A7", "INT-06": "RF05-A7",
    "INT-07": "RF05-A7", "INT-08": "RF05-A7", "INT-09": "RF01-A2",
    "IND-01": "RF12-A2", "IND-02": "RF14-A1", "IND-03": "RF14-A1", "IND-04": "RF14-A1", "IND-05": "RF14-A5", "IND-06": "RF14-A1",
    "IND-07": "RF14-A1", "IND-08": "RF15-A1", "IND-09": "RF17-A1", "IND-10": "RF17-A1", "IND-11": "RF17-A1", "IND-12": "RF17-A1",
    "IND-13": "RF17-A1", "IND-14": "RF18-A1 / RF18-A3", "IND-15": "RF18-A1", "IND-16": "RF18-A5", "IND-17": "RF01-A2", "IND-18": "RF01-A6",
    "ALO-01": "RF17-A2", "ALO-02": "RF17-A2", "ALO-03": "RF17-A2", "ALO-04": "RF17-A2", "ALO-05": "RF17-A2", "ALO-06": "RF01-A2",
    "CON-01": "RF06-A1",
    "ERR-01": "Constituição regra 4 / RFC 9457", "ERR-02": "RFC 9110 §15.5.21", "ERR-03": "RFC 9110 §15.5.10",
    "ERR-04": "LGPD art. 46 / OWASP API8", "ERR-05": "Constituição regra 2", "ERR-06": "RF04-A13", "ERR-07": "RF01-A2",
    "ERR-08": "Bean Validation", "ERR-09": "RF04-A13", "ERR-10": "RFC 9457", "ERR-11": "OWASP API8", "ERR-12": "Concorrência JPA",
    "SEC-01": "RF21-A9 / OWASP API8", "SEC-02": "LGPD art. 6º III", "SEC-03": "Isolamento de testes",
    "REP-01": "RF14-A3", "REP-02": "RF15-A1", "REP-03": "RF14-A8", "REP-04": "RF14-A3", "REP-05": "RF17-A1", "REP-06": "RF17-A1",
    "REP-07": "RF17-A1", "REP-08": "RF01-A1", "REP-09": "RF02-A2",
    "TRX-01": "RF14-A1 / RF14-A8", "TRX-02": "RF14-A3", "TRX-03": "RF14-A1 (atomicidade)", "TRX-04": "RF17-A1",
    "TRX-05": "RF14-A3", "TRX-06": "RF17-A1", "TRX-07": "RF14-A3", "TRX-08": "RF14-A6",
    "SEG-01": "RF01-A2 / RF01-A6", "SEG-02": "RF02-A8 / constituição regra 3", "SEG-03": "RF02-A8", "SEG-04": "RF01-A1 / RF01-A5",
    "SEG-05": "RF01-A2", "SEG-06": "RF01-A2 / RF02-A3", "SEG-07": "RF01-A1", "SEG-08": "RF01-A3", "SEG-09": "RF01-A6",
    "SEG-10": "OWASP API8 (CORS)", "SEG-11": "OWASP API8 (CORS)",
    "API-01": "openapi servers: /api/v1", "API-02": "openapi servers: /api/v1",
    "HDR-01": "RFC 9110 §10.2.2 / RF08-A1", "HDR-02": "RFC 9110 §10.2.2 / RF02-A1", "HDR-03": "RFC 9110 §10.2.2 / RF16-A1",
    "TUR-01": "RF04 / openapi /turmas/{id}", "TUR-02": "RF04 / openapi /turmas/{id}", "TUR-03": "RF04 / openapi /turmas/{id}/aprendizes",
    "UNI-01": "openapi /unidades",
    "FOT-01": "RF02 (foto de perfil)", "FOT-02": "RF02 (foto até 5 MB, valor-limite)", "FOT-03": "RF02 (JPG, PNG ou WEBP)",
    "FOT-04": "RF02-A8", "FOT-05": "RFC 9110 §15.5.5",
    "SVC-01": "openapi /cursos (regras do service)", "SVC-02": "RF07-A7", "SVC-03": "RF08-A1", "SVC-04": "RF02-A1 / RF02-A3",
    "SVC-05": "RF05-A7",
    "CNC-01": "RF16-A3 (concorrência)", "CNC-02": "RF02-A2 (e-mail único, concorrência)",
    "EML-01": "Notificações (SMTP simulado)",
}

PAYLOAD = {
    "CUR-05": '{"nome":"Eletroeletrônica","cargaHorariaHoras":1600,"ativo":true}',
    "CUR-06": '{"nome":<null | "" | "   ">,"cargaHorariaHoras":1600}',
    "CUR-07": '{"nome":"<200 caracteres>","cargaHorariaHoras":1600}', "CUR-08": '{"nome":"<201 caracteres>","cargaHorariaHoras":1600}',
    "CUR-09": '{"nome":"Mecatrônica Industrial","cargaHorariaHoras":1800}', "CUR-10": '{"nome":"Qualquer","cargaHorariaHoras":1600}',
    "CUR-11": '{"nome":"Sem Token","cargaHorariaHoras":1600}', "CUR-12": '{"nome":"Carga Negativa","cargaHorariaHoras":-40}',
    "CUR-13": '{"nome":"Com Location","cargaHorariaHoras":1600}',
    "DIS-04": '{"nome":"Comandos Elétricos","curso":{"id":1,"nome":"Mecatrônica"}}', "DIS-05": '{"nome":<null | "" | "   ">,"curso":{"id":1}}',
    "DIS-06": '{"nome":"<150 caracteres>","curso":{"id":1}}', "DIS-07": '{"nome":"<151 caracteres>","curso":{"id":1}}',
    "DIS-08": '{"nome":"Eletrônica Analógica","curso":{"id":1}}', "DIS-09": '{"nome":"Qualquer","curso":{"id":1}}',
    "OPO-04": '{"titulo":"Aprendiz de Manutenção Elétrica","quantidadeVagas":2,"area":"Manutenção","turno":"PRIMEIRO_TURNO","dataRecebimento":"2026-11-10","prazoIndicacao":"2026-12-10","statusOportunidade":"ABERTA"}',
    "OPO-05": 'corpo válido com "titulo": <null | "" | "   ">', "OPO-06": 'corpo válido com "titulo": "<200 caracteres>"',
    "OPO-07": 'corpo válido com "titulo": "<201 caracteres>"', "OPO-08": 'corpo válido com "dataRecebimento":"31/12/2026"',
    "OPO-09": 'corpo válido com "turno":"NOITE"', "OPO-10": 'corpo válido com "quantidadeVagas":1',
    "OPO-11": 'corpo válido com "quantidadeVagas": <0 | -1>', "OPO-12": "corpo válido (OPO-04)", "OPO-13": "corpo válido (OPO-04)",
    "OPO-14": "corpo válido (OPO-04)",
    "USU-05": '{"nome":"Colaborador Fictício","email":"colaborador@ficticio.test","senha":"<fictícia>","matricula":"FIC-0042","telefone":"47 90000-0000","role":"COORDENADOR"}',
    "USU-06": 'corpo válido com "email":"email-sem-arroba"', "USU-07": "corpo válido com o campo testado = null",
    "USU-08": 'corpo válido com "role":"SUPERUSUARIO"', "USU-10": 'corpo válido com "role":"ADMINISTRADOR"',
    "USU-11": '{"role":"ADMINISTRADOR"}', "USU-13": '{"nome":"Colaborador","email":"email-sem-arroba","role":"COORDENADOR"}',
    "ENT-04": '{"indicacaoId":3,"dataHora":"2026-12-01T14:00:00-03:00","localEntrevista":"Sala Fictícia 2","gestor":"Gestor Fictício","status":"AGENDADA"}',
    "ENT-05": 'corpo válido com "indicacaoId":null', "ENT-06": 'corpo válido com "localEntrevista":"<255 caracteres>"',
    "ENT-07": 'corpo válido com "localEntrevista":"<256 caracteres>"', "ENT-08": 'corpo válido com "dataHora":"amanhã às 14h"',
    "ENT-09": "corpo válido (ENT-04)", "ENT-10": '{"resultado":"APROVADO","observacao":"ok"}', "ENT-11": '{"resultado":""}',
    "ENT-12": '{"resultado":"<31 caracteres>"}', "ENT-13": '{"resultado":"APROVADO"}', "ENT-14": "corpo válido (ENT-04)",
    "ENT-15": '{"resultado":"APROVADO"}',
    "INT-04": '{"nome":"Automação","descricao":"Área fictícia"}', "INT-05": '{"nome":"Robótica Industrial"}',
    "INT-07": '{"nome":null,"descricao":"Sem nome"}', "INT-08": '{"nome":"<121 caracteres>"}',
    "IND-02": '{"oportunidadeId":20,"aprendizId":7}', "IND-04": '{"oportunidadeId":20,"aprendizId":"sete"}',
    "IND-05": '{"oportunidadeId":20,"aprendizId":7}', "IND-06": '{"oportunidadeId":20,"aprendizesIds":[7,8]}',
    "IND-07": '{"oportunidadeId":20,"aprendizesIds":[]}',
    "IND-09": '{"areaDestino":"Manutenção Elétrica","dataAlocacao":"2027-01-10","observacoes":"Alocação fictícia"}',
    "IND-10": 'corpo válido com "areaDestino": <null | "" | "   ">', "IND-11": 'corpo válido com "dataAlocacao":"2027-13-45"',
    "IND-12": "corpo válido (IND-09)", "IND-13": "corpo válido (IND-09)", "IND-17": '{"oportunidadeId":20,"aprendizId":7}',
    "IND-18": '{"oportunidadeId":20,"aprendizId":7}',
    "ALO-01": '{"status":"ENCERRADA"}', "ALO-02": '{"areaDestino":"Qualidade"}', "ALO-03": '{"status":"ATIVA"}',
    "ALO-04": '{"status":"PAUSADA"}', "ALO-05": '{"status":"ENCERRADA"}', "ALO-06": '{"status":"ENCERRADA"}',
    "ERR-08": '{"nome":"","quantidade":0}', "ERR-10": '{"nome": "Sem fechar chave"   (JSON sem "}")',
    "SEG-04": '{"email":"login-ativo@ficticio.test","senha":"<fictícia>"}',
    "SEG-05": '{"email":"login-ativo@ficticio.test","senha":"senha-errada"} e {"email":"nao-existe@ficticio.test",...}',
    "SEG-06": '{"email":"login-inativo@ficticio.test","senha":"<fictícia>"}', "SEG-07": "{}",
    "TRX-01": 'IndicacaoRequestDTO(oportunidadeId, aprendizId)', "TRX-02": "o mesmo pedido 2 vezes em sequência",
    "TRX-03": "IndicacaoBatchRequestDTO(oportunidadeId, [aprendizValido, 999999])", "TRX-04": "CriarAlocacaoRequestDTO(\"Manutenção\", hoje)",
    "TRX-05": "2 threads com o mesmo IndicacaoRequestDTO", "TRX-06": "2 threads com o mesmo CriarAlocacaoRequestDTO",
    "TRX-07": "o mesmo pedido 2 vezes em sequência", "TRX-08": "IndicacaoRequestDTO(987654, aprendizId)",
}

QUERY = {
    "CUR-01": "page=0&size=20", "OPO-01": "termo=solda&local=Fabril&status=ABERTA&area=Manutenção&page=0&size=10",
    "USU-01": "page=0&size=10", "IND-14": "turmaId=1&unidade=UFN", "IND-15": "turmaId=abc",
}

CABECALHO = {
    "CUR-11": "sem Authorization", "DIS-10": "sem Authorization", "OPO-15": "sem Authorization", "USU-14": "sem Authorization",
    "INT-09": "sem Authorization", "IND-17": "sem Authorization", "ALO-06": "sem Authorization",
    "IND-18": "Authorization: Bearer token-adulterado", "OPO-14": "@WithMockUser(OPORTUNIDADE_VISUALIZAR, INDICACAO_CRIAR)",
    "ENT-14": "@WithMockUser(ENTREVISTA_VISUALIZAR)", "ENT-15": "@WithMockUser(ENTREVISTA_VISUALIZAR)",
    "IND-05": "@WithMockUser(INDICACAO_VISUALIZAR, ALOCACAO_CRIAR)", "IND-16": "@WithMockUser(APRENDIZ_VISUALIZAR)",
    "IND-13": JWT.format("COORDENADOR"), "ALO-05": JWT.format("COORDENADOR"),
    "SEG-01": "sem Authorization", "SEG-02": "@WithMockUser(APRENDIZ_VISUALIZAR)", "SEG-03": "@WithMockUser(APRENDIZ_VISUALIZAR)",
    "SEG-04": "Content-Type: application/json", "SEG-05": "Content-Type: application/json", "SEG-06": "Content-Type: application/json",
    "SEG-07": "Content-Type: application/json", "SEG-08": "Authorization: Bearer <token emitido no login>",
    "SEG-09": "Authorization: Bearer <token com assinatura alterada>",
    "SEG-10": "Origin: https://site-malicioso.test; Access-Control-Request-Method: POST",
    "SEG-11": "Origin: http://localhost:3000; Access-Control-Request-Method: PATCH",
}
CABECALHO["USU-15"] = CABECALHO["USU-16"] = "— (teste de serviço com Mockito)"
for k in [f"USU-{i:02d}" for i in range(1, 14)]:
    CABECALHO.setdefault(k, "@WithMockUser(USUARIO_GERENCIAR)" if k not in ("USU-10", "USU-11", "USU-12") else "@WithMockUser(APRENDIZ_VISUALIZAR)")

# Verbo/endpoint para casos fora da camada HTTP
SEM_HTTP = {"REP": "Repositório JPA (H2)", "TRX": "IndicacaoService (H2)", "SEC": "Arquivos de configuração", "INF": "Contexto Spring",
            "SVC": "Service (Mockito, sem HTTP)", "CNC": "Service + H2 (2 threads)", "EML": "EmailService (SMTP simulado)",
            "FOT": "FotoUsuarioService (Mockito)"}

# Corpo enviado em cada rota dos testes de autorização (CT-SEG-02/03), igual ao ControleDeAcessoIntegrationTest
_APR = '{"nomeCompleto":"Aprendiz Fictício","matricula":"FIC-SEG-1","turmaId":1}'
_USU = '{"nome":"Invasor Fictício","email":"invasor@ficticio.test","senha":"<fictícia>","matricula":"FIC-INV","telefone":"47 90000-0000","role":"ADMINISTRADOR"}'
_OPO = '{"titulo":"Vaga Fictícia","quantidadeVagas":1,"turno":"PRIMEIRO_TURNO","statusOportunidade":"ABERTA"}'
_ENT = '{"indicacaoId":1,"localEntrevista":"Sala Fictícia"}'
CORPO_ROTA = {
    ("POST", "/api/v1/aprendizes"): _APR, ("PUT", "/api/v1/aprendizes/1"): _APR,
    ("POST", "/api/v1/aprendizes/1/conversas"): '{"conteudo":"Conversa fictícia"}',
    ("POST", "/api/v1/indicacoes"): '{"oportunidadeId":1,"aprendizId":1}',
    ("POST", "/api/v1/indicacoes/lote"): '{"oportunidadeId":1,"aprendizesIds":[1]}',
    ("POST", "/api/v1/indicacoes/1/alocacao"): '{"areaDestino":"Manutenção","dataAlocacao":"2027-01-10"}',
    ("PATCH", "/api/v1/alocacoes/1"): '{"status":"ENCERRADA"}',
    ("POST", "/usuarios"): _USU, ("PATCH", "/usuarios/1"): '{"role":"ADMINISTRADOR"}',
    ("POST", "/oportunidades"): _OPO, ("PUT", "/oportunidades/1"): _OPO,
    ("POST", "/entrevistas"): _ENT, ("PUT", "/entrevistas/1"): _ENT,
    ("POST", "/entrevistas/1/resultado"): '{"resultado":"APROVADO"}', ("PATCH", "/v1/turmas/1"): "{}",
}


ESPERADO = {
    "SEG-10": "preflight sem Access-Control-Allow-Origin", "SEG-11": "200 com PATCH em Access-Control-Allow-Methods",
    "USU-16": "colaborador inativo; repository.delete não chamado", "API-01": "≠ 404 (rota existe)", "API-02": "≠ 404 (rota existe)",
}


def payload(ct, verbo, endpoint, titulo):
    if ct in PAYLOAD:
        return PAYLOAD[ct]
    if ct == "SEG-01" and verbo in ("POST", "PUT", "PATCH"):
        return "sem corpo: o filtro JWT recusa a requisição antes do controller"
    if ct in ("SEG-02", "SEG-03"):
        return CORPO_ROTA.get((verbo, endpoint), "sem corpo")
    m = re.search(r"com corpo (\{.*\})\s*→", titulo)
    if m:
        return m.group(1)
    if verbo in ("POST", "PUT", "PATCH"):
        return "sem corpo"
    return "—"
ERR_ROTAS = {"01": "/teste/erros/nao-encontrado", "02": "/teste/erros/regra", "03": "/teste/erros/conflito", "04": "/teste/erros/integridade",
             "05": "/teste/erros/escopo", "06": "/teste/erros/requisicao", "07": "/teste/erros/credenciais", "08": "/teste/erros/corpo",
             "09": "/teste/erros/status/PAUSADA", "10": "/teste/erros/corpo", "11": "/teste/erros/inesperado", "12": "/teste/erros/concorrencia"}

# ---------------------------------------------------------------- leitura dos XML

def ler(diretorio, fase, ignorar_iguais_a=None):
    casos = []
    for arq in sorted(glob.glob(os.path.join(diretorio, "TEST-*.xml"))):
        fqn = os.path.basename(arq)[5:-4]
        if ignorar_iguais_a:
            gemeo = os.path.join(ignorar_iguais_a, os.path.basename(arq))
            if os.path.exists(gemeo) and open(gemeo, "rb").read() == open(arq, "rb").read():
                continue  # relatório antigo do gate que o perfil de NC não reexecutou
        raiz = ET.parse(arq).getroot()
        import datetime
        # Hora real da execução, gravada pelo Surefire no próprio XML (a data do arquivo muda ao copiá-lo).
        carimbo = (raiz.get("timestamp") or datetime.datetime.fromtimestamp(os.path.getmtime(arq)).isoformat())[:19]
        for tc in raiz.iter("testcase"):
            nome = tc.get("name")
            falha = tc.find("failure")
            if falha is None:
                falha = tc.find("error")
            pulado = tc.find("skipped") is not None
            msg = ""
            if falha is not None:
                msg = (falha.get("message") or (falha.text or "").strip().split("\n")[0] or falha.get("type", ""))
            casos.append(dict(fqn=fqn, nome=nome, fase=fase, carimbo=carimbo, tempo=tc.get("time"),
                              status="Pulado" if pulado else ("Reprovado" if falha is not None else "Aprovado"),
                              msg=html.unescape(msg)[:300], tipo=(falha.get("type") if falha is not None else "")))
    return casos

gate = ler(os.path.join(EVID, "gate"), "gate")
nc = ler(os.path.join(EVID, "nc"), "nao-conformidades", ignorar_iguais_a=os.path.join(EVID, "gate"))

CT_RE = re.compile(r"CT-([A-Z]{3})-(\d{2})")
NC_RE = re.compile(r"\[(NC-\d{2})\]")
HTTP_RE = re.compile(r"\b(GET|POST|PUT|PATCH|DELETE|OPTIONS)\"?\s+\"?(/[^\s\"]+)")
ESP_RE = re.compile(r"→\s*(\d{3})")


def obtido(caso, esperado):
    if caso["status"] == "Aprovado":
        return "conforme o esperado" if (not esperado or esperado.startswith("comportamento")) else esperado
    m = re.search(r"Status expected:<(\d+)> but was:<(\d+)>", caso["msg"])
    if m:
        return m.group(2)
    m = re.search(r"Content type expected:<([^>]*)> but was:<([^>]*)>", caso["msg"])
    if m:
        return f"status correto, Content-Type {m.group(2) or 'vazio'}"
    if "Response header" in caso["msg"]:
        return "cabeçalho ausente/presente indevidamente"
    if caso["tipo"] and "ServletException" in caso["tipo"]:
        return "exceção não tratada (propaga ao container → 500)"
    return caso["msg"].split("\n")[0][:140]


linhas = []
for caso in gate + nc:
    m = CT_RE.search(caso["nome"])
    if not m:
        continue
    mod, num = m.group(1), m.group(2)
    ct = f"{mod}-{num}"
    titulo = caso["nome"][m.start():]
    ncid = NC_RE.search(titulo)
    http = HTTP_RE.search(titulo)
    esperado = ESP_RE.search(titulo)
    esperado = esperado.group(1) if esperado else ESPERADO.get(ct) or ("comportamento descrito no caso (teste sem HTTP)" if mod in SEM_HTTP else "")
    if mod == "ERR":
        verbo, endpoint = ("POST" if num in ("08", "10") else "GET"), ERR_ROTAS[num]
    elif http:
        verbo, endpoint = http.group(1), http.group(2)
    else:
        verbo, endpoint = "—", SEM_HTTP.get(mod, "—")
    path = ", ".join(sorted(set(re.findall(r"\{(\w+)\}", endpoint)))) or ("id/abc" if "abc" in endpoint else "—")
    ordem, nome_mod, precond, cab_padrao = MODULOS[mod]
    linhas.append(OrderedDict([
        ("Ordem", ordem), ("ID", "CT-" + ct), ("Módulo", nome_mod), ("Requisito (RF / norma)", RF.get(ct, "—")),
        ("Caso de teste", titulo.split("·", 1)[-1].strip()), ("Pré-condição / dependência", precond),
        ("Verbo HTTP", verbo), ("Endpoint", endpoint), ("PathVariables", path), ("QueryParams", QUERY.get(ct, "—")),
        ("Cabeçalhos", CABECALHO.get(ct, cab_padrao)), ("Payload (JSON)", payload(ct, verbo, endpoint, titulo)),
        ("Status esperado", esperado), ("Status / resultado obtido", obtido(caso, esperado)),
        ("Resultado", caso["status"]), ("NC", ncid.group(1) if ncid else "—"),
        ("Evidência", f"target/surefire-reports/TEST-{caso['fqn']}.xml" + (f" · {caso['fqn']}-output.txt" if caso["fase"] != "gate" else "")),
        ("Comando", "./mvnw -B verify" if caso["fase"] == "gate" else "./mvnw -B test -Pnao-conformidades"),
        ("Executado em", caso["carimbo"].replace("T", " ")[:19]), ("Duração (s)", float(caso["tempo"] or 0)),
        ("Desvio observado", "" if caso["status"] == "Aprovado" else caso["msg"].split("\n")[0][:200]),
    ]))

linhas.sort(key=lambda l: (l["Ordem"], l["ID"], l["Endpoint"]))

# Regressão: testes pré-existentes (sem CT)
RF_RE = re.compile(r"rf(\d+)[_-]a(\d+)", re.I)
regressao = []
for caso in gate + nc:
    if CT_RE.search(caso["nome"]):
        continue
    rf = RF_RE.search(caso["nome"])
    ncid = ""
    if caso["fase"] != "gate":
        ncid = {"AuthLogoutControllerTest": "NC-11", "MigracaoCatalogoCompetenciasTest": "NC-13"}.get(caso["fqn"].split(".")[-1], "NC-12")
    regressao.append(OrderedDict([
        ("Classe", caso["fqn"].replace("com.example.WEG_Selection.", "")), ("Método", caso["nome"]),
        ("Requisito", f"RF{int(rf.group(1)):02d}-A{rf.group(2)}" if rf else "—"), ("Resultado", caso["status"]),
        ("NC", ncid or "—"), ("Desvio observado", "" if caso["status"] == "Aprovado" else caso["msg"].split("\n")[0][:200]),
        ("Executado em", caso["carimbo"].replace("T", " ")[:19]),
    ]))
regressao.sort(key=lambda l: (l["Classe"], l["Método"]))

# ---------------------------------------------------------------- CSVs (um por aba)
import csv
os.makedirs(SAIDA, exist_ok=True)

def gravar(nome, registros):
    with open(os.path.join(SAIDA, nome), "w", newline="", encoding="utf-8") as f:
        w = csv.writer(f)
        w.writerow(list(registros[0].keys()))
        for r in registros:
            w.writerow([("'" + v) if isinstance(v, str) and v != "" and v[0] == "=" else v for v in r.values()])

total = len(linhas)
aprov = sum(1 for l in linhas if l["Resultado"] == "Aprovado")
reprov = total - aprov
ids = Counter(l["ID"] for l in linhas)
ncs = sorted({l["NC"] for l in linhas if l["NC"] != "—"} | {r["NC"] for r in regressao if r["NC"] != "—"})
por_mod = OrderedDict()
for l in linhas:
    por_mod.setdefault((l["Ordem"], l["Módulo"]), Counter())[l["Resultado"]] += 1
resumo = [OrderedDict([("Ordem", o), ("Módulo", m), ("Casos (IDs)", len({l["ID"] for l in linhas if l["Módulo"] == m})),
                       ("Execuções", c["Aprovado"] + c["Reprovado"]), ("Aprovado", c["Aprovado"]), ("Reprovado", c["Reprovado"])])
          for (o, m), c in por_mod.items()]
gravar("1-resumo-por-modulo.csv", resumo)
gravar("2-execucao-api.csv", linhas)
gravar("3-regressao-existente.csv", regressao)
sys.stdout.reconfigure(encoding="utf-8")
print(f"casos CT: {len(ids)} | execuções: {total} | aprovadas: {aprov} | reprovadas: {reprov} | regressão: {len(regressao)} "
      f"(aprov {sum(1 for r in regressao if r['Resultado']=='Aprovado')}) | NCs: {ncs}")
print("sem RF:", sorted(i for i in ids if i[3:] not in RF))
print("datas:", min(l["Executado em"] for l in linhas), max(l["Executado em"] for l in linhas))

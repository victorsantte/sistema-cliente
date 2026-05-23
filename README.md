# Sistema de Gerenciamento de Clientes (CRUD + API ViaCEP)

Esta é uma aplicação Java SE de terminal que implementa um CRUD completo para duas entidades relacionadas (Cliente e Endereço). O projeto consome a API pública do ViaCEP para enriquecimento automático de dados e utiliza MySQL para persistência.

## 📌 Tecnologias Utilizadas
- **Java** (Utiliza `java.net.http.HttpClient`)
- **MySQL** (Banco de dados relacional)
- **JDBC** (Persistência e manipulação direta via SQL)
- **Gson** (Manipulação do JSON retornado pela API)
- **Dotenv-Java** (Gerenciamento de variáveis de ambiente)

## ⚙️ Pré-requisitos
- JDK instalado.
- Maven instalado.
- Servidor MySQL rodando localmente.

## 🚀 Como instalar e executar

**1. Clone o repositório**
```bash
git clone https://github.com/victorsantte/sistema-cliente.git
cd seu-repo
````
## 2. Configure o Banco de Dados

Execute o script SQL fornecido no SGBD de sua preferência para criar o banco `sistema_clientes` e as tabelas `cliente` e `endereco`.

## 3. Configure as Variáveis de Ambiente

Na raiz do projeto, renomeie o arquivo `.env.example` para `.env` e preencha com os dados do seu banco:

```env
DB_URL=jdbc:mysql://localhost:3306/sistema_clientes
DB_USER=root
DB_PASSWORD=sua_senha
```

## 4. Instale as dependências e rode o projeto

Compile e execute o projeto via Maven ou rode diretamente a classe `App.java` na sua IDE.
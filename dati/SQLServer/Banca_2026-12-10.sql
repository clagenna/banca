USE [master]
GO
/****** Oggetto: Database [Banca]    Data dello script 10/12/2026 18:24:12 ******/
IF NOT EXISTS (SELECT name FROM sys.databases WHERE name = N'Banca')
BEGIN
CREATE DATABASE [Banca]
 CONTAINMENT = NONE
 ON  PRIMARY 
( NAME = N'Banca', FILENAME = N'F:\SQL2022\MSSQL16.MSSQLSERVER\MSSQL\DATA\Banca_Banca.mdf' , SIZE = 65536KB , MAXSIZE = UNLIMITED, FILEGROWTH = 2048KB )
 LOG ON 
( NAME = N'Banca_log', FILENAME = N'F:\SQL2022\MSSQL16.MSSQLSERVER\MSSQL\DATA\Banca_Banca_log.ldf' , SIZE = 12288KB , MAXSIZE = 2048GB , FILEGROWTH = 2048KB )
END
GO
IF (1 = FULLTEXTSERVICEPROPERTY('IsFullTextInstalled'))
begin
EXEC [Banca].[dbo].[sp_fulltext_database] @action = 'enable'
end
GO
ALTER DATABASE [Banca] SET ANSI_NULL_DEFAULT OFF 
GO
ALTER DATABASE [Banca] SET ANSI_NULLS OFF 
GO
ALTER DATABASE [Banca] SET ANSI_PADDING OFF 
GO
ALTER DATABASE [Banca] SET ANSI_WARNINGS OFF 
GO
ALTER DATABASE [Banca] SET ARITHABORT OFF 
GO
ALTER DATABASE [Banca] SET AUTO_CLOSE OFF 
GO
ALTER DATABASE [Banca] SET AUTO_SHRINK OFF 
GO
ALTER DATABASE [Banca] SET AUTO_UPDATE_STATISTICS ON 
GO
ALTER DATABASE [Banca] SET CURSOR_CLOSE_ON_COMMIT OFF 
GO
ALTER DATABASE [Banca] SET CURSOR_DEFAULT  GLOBAL 
GO
ALTER DATABASE [Banca] SET CONCAT_NULL_YIELDS_NULL OFF 
GO
ALTER DATABASE [Banca] SET NUMERIC_ROUNDABORT OFF 
GO
ALTER DATABASE [Banca] SET QUOTED_IDENTIFIER OFF 
GO
ALTER DATABASE [Banca] SET RECURSIVE_TRIGGERS OFF 
GO
ALTER DATABASE [Banca] SET  DISABLE_BROKER 
GO
ALTER DATABASE [Banca] SET AUTO_UPDATE_STATISTICS_ASYNC OFF 
GO
ALTER DATABASE [Banca] SET DATE_CORRELATION_OPTIMIZATION OFF 
GO
ALTER DATABASE [Banca] SET TRUSTWORTHY OFF 
GO
ALTER DATABASE [Banca] SET ALLOW_SNAPSHOT_ISOLATION OFF 
GO
ALTER DATABASE [Banca] SET PARAMETERIZATION SIMPLE 
GO
ALTER DATABASE [Banca] SET READ_COMMITTED_SNAPSHOT OFF 
GO
ALTER DATABASE [Banca] SET HONOR_BROKER_PRIORITY OFF 
GO
ALTER DATABASE [Banca] SET RECOVERY SIMPLE 
GO
ALTER DATABASE [Banca] SET  MULTI_USER 
GO
ALTER DATABASE [Banca] SET PAGE_VERIFY CHECKSUM  
GO
ALTER DATABASE [Banca] SET DB_CHAINING OFF 
GO
ALTER DATABASE [Banca] SET FILESTREAM( NON_TRANSACTED_ACCESS = OFF ) 
GO
ALTER DATABASE [Banca] SET TARGET_RECOVERY_TIME = 60 SECONDS 
GO
ALTER DATABASE [Banca] SET DELAYED_DURABILITY = DISABLED 
GO
EXEC sys.sp_db_vardecimal_storage_format N'Banca', N'ON'
GO
ALTER DATABASE [Banca] SET QUERY_STORE = ON
GO
ALTER DATABASE [Banca] SET QUERY_STORE (OPERATION_MODE = READ_WRITE, CLEANUP_POLICY = (STALE_QUERY_THRESHOLD_DAYS = 30), DATA_FLUSH_INTERVAL_SECONDS = 900, INTERVAL_LENGTH_MINUTES = 60, MAX_STORAGE_SIZE_MB = 1000, QUERY_CAPTURE_MODE = AUTO, SIZE_BASED_CLEANUP_MODE = AUTO, MAX_PLANS_PER_QUERY = 200)
GO
USE [Banca]
GO
/****** Oggetto: Table [dbo].[causali]    Data dello script 10/12/2026 18:24:13 ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
IF NOT EXISTS (SELECT * FROM sys.objects WHERE object_id = OBJECT_ID(N'[dbo].[causali]') AND type in (N'U'))
BEGIN
CREATE TABLE [dbo].[causali](
	[abicaus] [varchar](32) NOT NULL,
	[descrcaus] [nvarchar](256) NULL,
	[costo] [int] NULL,
 CONSTRAINT [PK_causali] PRIMARY KEY CLUSTERED 
(
	[abicaus] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON) ON [PRIMARY]
) ON [PRIMARY]
END
GO
/****** Oggetto: Table [dbo].[movimenti]    Data dello script 10/12/2026 18:24:13 ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
IF NOT EXISTS (SELECT * FROM sys.objects WHERE object_id = OBJECT_ID(N'[dbo].[movimenti]') AND type in (N'U'))
BEGIN
CREATE TABLE [dbo].[movimenti](
	[id] [int] IDENTITY(1,1) NOT NULL,
	[tipo] [nvarchar](32) NOT NULL,
	[idfile] [int] NULL,
	[dtmov] [datetime] NULL,
	[dtval] [datetime] NULL,
	[dare] [money] NULL,
	[avere] [money] NULL,
	[descr] [nvarchar](512) NULL,
	[abicaus] [nvarchar](32) NULL,
	[cardid] [nvarchar](20) NULL,
	[idCodStat] [int] NULL,
PRIMARY KEY CLUSTERED 
(
	[id] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON) ON [PRIMARY]
) ON [PRIMARY]
END
GO
/****** Oggetto: Table [dbo].[CodiciStat]    Data dello script 10/12/2026 18:24:13 ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
IF NOT EXISTS (SELECT * FROM sys.objects WHERE object_id = OBJECT_ID(N'[dbo].[CodiciStat]') AND type in (N'U'))
BEGIN
CREATE TABLE [dbo].[CodiciStat](
	[idCodStat] [int] IDENTITY(1,1) NOT NULL,
	[codstat] [varchar](12) NOT NULL,
	[descrstat] [varchar](256) NOT NULL,
 CONSTRAINT [PK_CodiciStat] PRIMARY KEY CLUSTERED 
(
	[idCodStat] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON) ON [PRIMARY]
) ON [PRIMARY]
END
GO
/****** Oggetto: View [dbo].[listaMovimenti]    Data dello script 10/12/2026 18:24:13 ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
IF NOT EXISTS (SELECT * FROM sys.views WHERE object_id = OBJECT_ID(N'[dbo].[listaMovimenti]'))
EXEC dbo.sp_executesql @statement = N'




CREATE   view [dbo].[listaMovimenti]
as 
SELECT tipo
      ,id 
      ,idfile
      ,dtmov
      ,dtval
      , SUBSTRING( convert(varchar,dtmov,102), 1,7) as movstr
      , SUBSTRING( convert(varchar,dtval,102), 1,7) as valstr
      ,dare
      ,avere
      ,cardid
      ,descr
      ,mo.abicaus
	  ,ca.descrcaus
	  ,ca.costo
	  ,mo.idCodStat
      ,cs.codstat
	  ,cs.descrstat
	  ,0 as flag
  FROM movimenti mo
    left outer join causali ca
	  on mo.abicaus = ca.abicaus
	left outer join CodiciStat cs
	  on mo.idCodStat=cs.idCodStat
' 
GO
/****** Oggetto: View [dbo].[MovimentiDoppi]    Data dello script 10/12/2026 18:24:13 ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
IF NOT EXISTS (SELECT * FROM sys.views WHERE object_id = OBJECT_ID(N'[dbo].[MovimentiDoppi]'))
EXEC dbo.sp_executesql @statement = N'CREATE VIEW [dbo].[MovimentiDoppi]
AS
WITH grup (
        conta
      ,tipo
      ,dtmov
      ,dare
      ,avere
   )  as (
SELECT 
	count(*) as conta
      ,tipo
      ,dtmov
      ,dare
      ,avere
  FROM listaMovimenti
  GROUP BY 
      tipo
      ,dtmov
      ,dare
      ,avere
)
SELECT li.* 
   FROM dbo.listaMovimenti li
	FULL OUTER JOIN grup 
      ON li.tipo = grup.tipo
      AND li.dtmov = grup.dtmov
	  AND li.dare = grup.dare
      AND li.avere = grup.avere
	  
	WHERE 1=1
	  AND grup.conta > 1
	  AND ( grup.dare + grup.avere ) >= 0
-- ORDER BY dtmov, dare

' 
GO
/****** Oggetto: Table [dbo].[descr2stat]    Data dello script 10/12/2026 18:24:13 ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
IF NOT EXISTS (SELECT * FROM sys.objects WHERE object_id = OBJECT_ID(N'[dbo].[descr2stat]') AND type in (N'U'))
BEGIN
CREATE TABLE [dbo].[descr2stat](
	[id] [int] IDENTITY(1,1) NOT NULL,
	[descrizione] [nvarchar](512) NOT NULL,
	[codstat] [nchar](10) NULL,
	[embedding] [text] NULL,
 CONSTRAINT [PK_descr2stat] PRIMARY KEY CLUSTERED 
(
	[id] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON) ON [PRIMARY]
) ON [PRIMARY] TEXTIMAGE_ON [PRIMARY]
END
GO
/****** Oggetto: Table [dbo].[impFiles]    Data dello script 10/12/2026 18:24:13 ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
IF NOT EXISTS (SELECT * FROM sys.objects WHERE object_id = OBJECT_ID(N'[dbo].[impFiles]') AND type in (N'U'))
BEGIN
CREATE TABLE [dbo].[impFiles](
	[id] [int] IDENTITY(1,1) NOT NULL,
	[filename] [varchar](128) NOT NULL,
	[reldir] [varchar](128) NOT NULL,
	[size] [int] NULL,
	[qtarecs] [int] NULL,
	[dtmin] [datetime] NULL,
	[dtmax] [datetime] NULL,
	[ultagg] [datetime] NULL,
PRIMARY KEY CLUSTERED 
(
	[id] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON) ON [PRIMARY]
) ON [PRIMARY]
END
GO
SET ANSI_PADDING ON
GO
/****** Oggetto: Index [uix_codstat]    Data dello script 10/12/2026 18:24:13 ******/
IF NOT EXISTS (SELECT * FROM sys.indexes WHERE object_id = OBJECT_ID(N'[dbo].[CodiciStat]') AND name = N'uix_codstat')
CREATE UNIQUE NONCLUSTERED INDEX [uix_codstat] ON [dbo].[CodiciStat]
(
	[codstat] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, IGNORE_DUP_KEY = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON) ON [PRIMARY]
GO
SET ANSI_PADDING ON
GO
/****** Oggetto: Index [UXImpFiles]    Data dello script 10/12/2026 18:24:13 ******/
IF NOT EXISTS (SELECT * FROM sys.indexes WHERE object_id = OBJECT_ID(N'[dbo].[impFiles]') AND name = N'UXImpFiles')
CREATE UNIQUE NONCLUSTERED INDEX [UXImpFiles] ON [dbo].[impFiles]
(
	[filename] ASC,
	[reldir] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, IGNORE_DUP_KEY = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON) ON [PRIMARY]
GO
SET ANSI_PADDING ON
GO
/****** Oggetto: Index [IXMovim]    Data dello script 10/12/2026 18:24:13 ******/
IF NOT EXISTS (SELECT * FROM sys.indexes WHERE object_id = OBJECT_ID(N'[dbo].[movimenti]') AND name = N'IXMovim')
CREATE NONCLUSTERED INDEX [IXMovim] ON [dbo].[movimenti]
(
	[tipo] ASC,
	[dtmov] ASC,
	[dtval] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON) ON [PRIMARY]
GO
IF NOT EXISTS (SELECT * FROM sys.foreign_keys WHERE object_id = OBJECT_ID(N'[dbo].[FK_Impfile_movim]') AND parent_object_id = OBJECT_ID(N'[dbo].[movimenti]'))
ALTER TABLE [dbo].[movimenti]  WITH CHECK ADD  CONSTRAINT [FK_Impfile_movim] FOREIGN KEY([idfile])
REFERENCES [dbo].[impFiles] ([id])
GO
IF  EXISTS (SELECT * FROM sys.foreign_keys WHERE object_id = OBJECT_ID(N'[dbo].[FK_Impfile_movim]') AND parent_object_id = OBJECT_ID(N'[dbo].[movimenti]'))
ALTER TABLE [dbo].[movimenti] CHECK CONSTRAINT [FK_Impfile_movim]
GO
USE [master]
GO
ALTER DATABASE [Banca] SET  READ_WRITE 
GO

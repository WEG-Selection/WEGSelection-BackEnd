package com.example.WEG_Selection.auth.event;

/** Evento interno destinado ao adaptador de email; contém código de uso único. Atende RF03-A2. */
public record CodigoRecuperacaoSenhaEvent(String email, String codigo) { }

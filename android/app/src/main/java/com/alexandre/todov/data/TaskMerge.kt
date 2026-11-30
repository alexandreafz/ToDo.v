package com.alexandre.todov.data

/**
 * Mesclagem de três vias, linha a linha (cada tarefa é uma linha).
 *
 * - [base]: o conteúdo do arquivo da última vez que o lemos/gravamos;
 * - [mine]: a nossa lista atual (base + as alterações feitas aqui);
 * - [theirs]: o que está no arquivo agora (base + alterações vindas da sincronização).
 *
 * Aplica sobre [theirs] as linhas que removemos e as que acrescentamos desde [base].
 * Editar uma tarefa = remover a linha antiga e acrescentar a nova. Assim nenhuma alteração
 * se perde: se os dois lados editaram a mesma tarefa de formas diferentes, ficam as duas versões.
 */
object TaskMerge {

    fun merge(base: List<String>, mine: List<String>, theirs: List<String>): List<String> {
        val removed = base.toMutableList().apply { mine.forEach { remove(it) } }
        val added = mine.toMutableList().apply { base.forEach { remove(it) } }

        val result = theirs.toMutableList()
        removed.forEach { result.remove(it) }
        // Se o outro lado já fez a mesma alteração (ex.: mesma tarefa importada da agenda), não duplica
        added.forEach { if (it !in result) result.add(it) }
        return result
    }

    /** Mesmas linhas, em qualquer ordem. */
    fun sameLines(a: List<String>, b: List<String>): Boolean = a.sorted() == b.sorted()
}

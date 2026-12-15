package com.syllabusquiz.app.data

data class ProblemQuestion(
    val id: String,
    val unit: String,
    val title: String,
    val question: String,
    val steps: List<String>
)

val mth401ProblemQuestions: List<ProblemQuestion> = listOf(
    // ==================== UNIT 1: GRAPH THEORY I ====================
    ProblemQuestion(
        id = "u1_q1",
        unit = "Unit 1: Graph Theory I",
        title = "Q1. Dijkstra's Shortest Path Algorithm (10 Marks)",
        question = "Find the shortest path from vertex A to all other vertices in the weighted directed graph with edges: A->B(4), A->C(2), B->C(1), B->D(5), C->B(1), C->D(8), C->E(10), D->E(2), D->F(6), E->F(3). Show the distance table at each step.",
        steps = listOf(
            "Initialize distances: \$d(A)=0\$, \$d(B)=\\infty\$, \$d(C)=\\infty\$, \$d(D)=\\infty\$, \$d(E)=\\infty\$, \$d(F)=\\infty\$.",
            "Select \$A\$ (\$d=0\$). Relax outgoing edges: \$d(B)=\\min(\\infty, 0+4)=4\$, \$d(C)=\\min(\\infty, 0+2)=2\$. Visited: \$\\{A\\}\$.",
            "Select \$C\$ (\$d=2\$). Relax: \$d(B)=\\min(4, 2+1)=3\$, \$d(D)=\\min(\\infty, 2+8)=10\$, \$d(E)=\\min(\\infty, 2+10)=12\$. Visited: \$\\{A,C\\}\$.",
            "Select \$B\$ (\$d=3\$). Relax: \$d(D)=\\min(10, 3+5)=8\$. Visited: \$\\{A,C,B\\}\$.",
            "Select \$D\$ (\$d=8\$). Relax: \$d(E)=\\min(12, 8+2)=10\$, \$d(F)=\\min(\\infty, 8+6)=14\$. Visited: \$\\{A,C,B,D\\}\$.",
            "Select \$E\$ (\$d=10\$). Relax: \$d(F)=\\min(14, 10+3)=13\$. Visited: \$\\{A,C,B,D,E\\}\$.",
            "Select \$F\$ (\$d=13\$). All vertices visited.",
            "Final Shortest Distances: \$A=0\$, \$C=2\\ (A\\to C)\$, \$B=3\\ (A\\to C\\to B)\$, \$D=8\\ (A\\to C\\to B\\to D)\$, \$E=10\\ (A\\to C\\to B\\to D\\to E)\$, \$F=13\\ (A\\to C\\to B\\to D\\to E\\to F)\$."
        )
    ),
    ProblemQuestion(
        id = "u1_q2",
        unit = "Unit 1: Graph Theory I",
        title = "Q2. Graph Isomorphism Verification (10 Marks)",
        question = "Determine whether G1 and G2 are isomorphic. G1 has vertices {1,2,3,4,5,6} with edges: (1,2),(2,3),(3,4),(4,5),(5,6),(6,1),(1,4),(2,5),(3,6). G2 has vertices {a,b,c,d,e,f} with edges: (a,b),(b,c),(c,d),(d,e),(e,f),(f,a),(a,d),(b,e),(c,f).",
        steps = listOf(
            "Check vertex count: \$|V(G_1)| = 6\$ and \$|V(G_2)| = 6\$.",
            "Check edge count: \$|E(G_1)| = 9\$ and \$|E(G_2)| = 9\$.",
            "Check degree sequence: Every vertex in \$G_1\$ and \$G_2\$ has degree \$3\$ (both are \$3\$-regular).",
            "Define bijection \$f: V(G_1) \\to V(G_2)\$ by \$f(1)=a,\\ f(2)=b,\\ f(3)=c,\\ f(4)=d,\\ f(5)=e,\\ f(6)=f\$.",
            "Verify adjacency preservation: \$(u,v)\\in E(G_1) \\iff (f(u),f(v))\\in E(G_2)\$ holds for all \$9\$ edges.",
            "Conclusion: \$G_1 \\cong G_2\$ (both are isomorphic to \$K_{3,3}\$)."
        )
    ),
    ProblemQuestion(
        id = "u1_q3",
        unit = "Unit 1: Graph Theory I",
        title = "Q3. Adjacency Matrix & Walk Counting (10 Marks)",
        question = "For the undirected graph G with vertices {v1,v2,v3,v4} and edges {v1v2, v1v3, v2v3, v2v4, v3v4}, write the adjacency matrix A, incidence matrix M, and find the number of walks of length 2 from v1 to v4 using A^2.",
        steps = listOf(
            "Adjacency Matrix \$A\$ (\$4\\times 4\$): \$\$A = \\begin{bmatrix} 0 & 1 & 1 & 0 \\\\ 1 & 0 & 1 & 1 \\\\ 1 & 1 & 0 & 1 \\\\ 0 & 1 & 1 & 0 \\end{bmatrix}\$\$",
            "Incidence Matrix \$M\$ (\$4\\times 5\$) for \$e_1=v_1v_2, e_2=v_1v_3, e_3=v_2v_3, e_4=v_2v_4, e_5=v_3v_4\$: \$\$M = \\begin{bmatrix} 1 & 1 & 0 & 0 & 0 \\\\ 1 & 0 & 1 & 1 & 0 \\\\ 0 & 1 & 1 & 0 & 1 \\\\ 0 & 0 & 0 & 1 & 1 \\end{bmatrix}\$\$",
            "Number of walks of length \$2\$ from \$v_1\$ to \$v_4\$ is \$(A^2)_{1,4}\$:",
            "\$\$(A^2)_{1,4} = \\sum_{k=1}^{4} A_{1,k} A_{k,4} = (0)(0) + (1)(1) + (1)(1) + (0)(0) = 2\$\$",
            "Conclusion: There are \$2\$ walks of length \$2\$ from \$v_1\$ to \$v_4\$ (\$v_1\\to v_2\\to v_4\$ and \$v_1\\to v_3\\to v_4\$)."
        )
    ),
    ProblemQuestion(
        id = "u1_q4",
        unit = "Unit 1: Graph Theory I",
        title = "Q4. Special Graphs & Handshaking Lemma (10 Marks)",
        question = "A simple graph G has 10 vertices and is k-regular. If G has 20 edges, find k. Also determine the number of edges in K_8, C_10, W_7, Q_4 (4-cube), and K_{4,5}.",
        steps = listOf(
            "By Handshaking Lemma: \$\\sum_{v\\in V} \\deg(v) = 2|E| \\implies 10k = 2(20) = 40 \\implies k = 4\$.",
            "Complete graph \$K_8\$: \$|E(K_n)| = \\frac{n(n-1)}{2} = \\frac{8\\times 7}{2} = 28\$.",
            "Cycle graph \$C_{10}\$: \$|E(C_n)| = n = 10\$.",
            "Wheel graph \$W_7\$: \$|E(W_n)| = 2n = 2(7) = 14\$.",
            "Hypercube \$Q_4\$: \$|E(Q_n)| = n\\cdot 2^{n-1} = 4\\cdot 2^3 = 32\$.",
            "Complete bipartite \$K_{4,5}\$: \$|E(K_{m,n})| = m\\cdot n = 4\\times 5 = 20\$."
        )
    ),
    ProblemQuestion(
        id = "u1_q5",
        unit = "Unit 1: Graph Theory I",
        title = "Q5. Bipartite Graph & Odd Cycle Test (10 Marks)",
        question = "Check whether the graph G with vertices {1,2,3,4,5,6} and edges (1,2),(2,3),(3,4),(4,5),(5,6),(6,1),(1,3) is bipartite. Justify using 2-coloring and odd-cycle theorem.",
        steps = listOf(
            "Theorem: A graph \$G\$ is bipartite if and only if it contains no odd-length cycle.",
            "Inspect edges \$(1,2), (2,3), (1,3)\$: they form a cycle \$1 \\to 2 \\to 3 \\to 1\$ of length \$3\$ (odd).",
            "2-Coloring attempt: Set \$c(1)=\\text{Red} \\implies c(2)=\\text{Blue} \\implies c(3)=\\text{Red}\$.",
            "Since edge \$(1,3)\$ connects two Red vertices, proper 2-coloring is impossible.",
            "Conclusion: \$G\$ is NOT bipartite."
        )
    ),

    // ==================== UNIT 2: GRAPH THEORY II ====================
    ProblemQuestion(
        id = "u2_q1",
        unit = "Unit 2: Graph Theory II",
        title = "Q1. Euler's Formula & Planarity Proof (10 Marks)",
        question = "A connected planar graph has 8 vertices and 13 edges. Find the number of regions (faces). Also prove that K_5 is non-planar using Euler's inequality.",
        steps = listOf(
            "Euler's Formula for connected planar graphs: \$V - E + F = 2\$.",
            "Substitute \$V=8, E=13\$: \$8 - 13 + F = 2 \\implies F = 7\$ regions.",
            "For \$K_5\$: \$V = 5\$, \$E = \\frac{5\\times 4}{2} = 10\$.",
            "For any simple connected planar graph with \$V \\ge 3\$: \$E \\le 3V - 6\$.",
            "Check \$K_5\$: \$3V - 6 = 3(5) - 6 = 9\$. Since \$E = 10 > 9\$, \$K_5\$ violates the inequality.",
            "Conclusion: \$F = 7\$ regions; \$K_5\$ is non-planar."
        )
    ),
    ProblemQuestion(
        id = "u2_q2",
        unit = "Unit 2: Graph Theory II",
        title = "Q2. Kruskal's Minimum Spanning Tree (10 Marks)",
        question = "Find the Minimum Spanning Tree (MST) and its total weight for the graph with vertices {A,B,C,D,E,F} and edges: (A,B,4), (A,C,2), (B,C,1), (B,D,5), (C,D,8), (C,E,10), (D,E,2), (D,F,6), (E,F,3).",
        steps = listOf(
            "Sort edges by weight: \$(B,C,1), (A,C,2), (D,E,2), (E,F,3), (A,B,4), (B,D,5), (D,F,6), (C,D,8), (C,E,10)\$.",
            "Add \$(B,C,1)\$, \$(A,C,2)\$, \$(D,E,2)\$, \$(E,F,3)\$ (no cycles formed).",
            "Skip \$(A,B,4)\$ because \$A-B-C-A\$ forms a cycle.",
            "Add \$(B,D,5)\$ to connect components. Now \$|E_{\\text{MST}}| = V - 1 = 5\$. Stop.",
            "Total Weight: \$W = 1 + 2 + 2 + 3 + 5 = 13\$."
        )
    ),
    ProblemQuestion(
        id = "u2_q3",
        unit = "Unit 2: Graph Theory II",
        title = "Q3. Graph Coloring & Chromatic Number (10 Marks)",
        question = "Find the chromatic number χ(G) of: (a) Wheel graph W_6 (6 outer vertices + 1 hub), (b) Complete bipartite graph K_{3,4}, (c) Petersen graph.",
        steps = listOf(
            "(a) \$W_6\$: Outer cycle \$C_6\$ is even, so \$\\chi(C_6) = 2\$. The hub is adjacent to all \$6\$ vertices, requiring a \$3^\\text{rd}\$ color. Thus \$\\chi(W_6) = 3\$.",
            "(b) \$K_{3,4}\$: Every bipartite graph with \$|E| \\ge 1\$ is \$2\$-colorable. Thus \$\\chi(K_{3,4}) = 2\$.",
            "(c) Petersen graph: Contains \$5\$-cycles (odd), so \$\\chi \\ge 3\$. It is \$3\$-regular and not \$K_4\$, so by Brooks' Theorem \$\\chi \\le 3\$. Thus \$\\chi(\\text{Petersen}) = 3\$."
        )
    ),
    ProblemQuestion(
        id = "u2_q4",
        unit = "Unit 2: Graph Theory II",
        title = "Q4. Infix, Prefix & Postfix Conversion (10 Marks)",
        question = "Convert the infix expression ((A + B) * C - (D - E) ^ (F + G)) into both Prefix (Polish) and Postfix (Reverse Polish) notation.",
        steps = listOf(
            "Sub-expression \$(A+B)\$: Postfix \$AB+\$, Prefix \$+AB\$.",
            "Multiply by \$C\$: Postfix \$AB+C*\$, Prefix \$*+ABC\$.",
            "Exponentiation \$(D-E)\\wedge(F+G)\$: Postfix \$DE-FG+\\wedge\$, Prefix \$\\wedge-DE+FG\$.",
            "Combine with subtraction \$-\$:",
            "Postfix: \$AB+C*DE-FG+\\wedge-\$",
            "Prefix: \$-*+ABC\\wedge-DE+FG\$"
        )
    ),
    ProblemQuestion(
        id = "u2_q5",
        unit = "Unit 2: Graph Theory II",
        title = "Q5. Rooted Tree & Decision Tree Bounds (10 Marks)",
        question = "A full m-ary tree has m=3 and 25 internal vertices. Find the total number of vertices n and the number of leaves l. Also find the minimum height of a binary decision tree with 100 leaves.",
        steps = listOf(
            "Total vertices in a full \$m\$-ary tree: \$n = m\\cdot i + 1 = 3(25) + 1 = 76\$.",
            "Number of leaves: \$l = n - i = 76 - 25 = 51\$ (or \$l = (m-1)i + 1 = 51\$).",
            "Binary decision tree height \$h\$ for \$L=100\$ leaves: \$L \\le 2^h \\implies h \\ge \\lceil \\log_2(100) \\rceil\$.",
            "Since \$2^6 = 64 < 100 \\le 128 = 2^7\$, minimum height \$h = 7\$."
        )
    ),

    // ==================== UNIT 3: NUMBER THEORY & CRYPTOGRAPHY ====================
    ProblemQuestion(
        id = "u3_q1",
        unit = "Unit 3: Number Theory & Cryptography",
        title = "Q1. Euclidean Algorithm & Bezout's Identity (10 Marks)",
        question = "Use the Euclidean algorithm to find gcd(1180, 482) and express it as a linear combination 1180x + 482y using Bezout's lemma.",
        steps = listOf(
            "Euclidean divisions: \$1180 = 2(482) + 216\$, \$482 = 2(216) + 50\$, \$216 = 4(50) + 16\$, \$50 = 3(16) + 2\$, \$16 = 8(2) + 0\$.",
            "Thus \$\\gcd(1180, 482) = 2\$.",
            "Back-substitution: \$2 = 50 - 3(16) = 50 - 3(216 - 4\\cdot 50) = 13(50) - 3(216)\$.",
            "\$2 = 13(482 - 2\\cdot 216) - 3(216) = 13(482) - 29(216)\$.",
            "\$2 = 13(482) - 29(1180 - 2\\cdot 482) = -29(1180) + 71(482)\$.",
            "Final Answer: \$\\gcd = 2\$, \$x = -29\$, \$y = 71\$."
        )
    ),
    ProblemQuestion(
        id = "u3_q2",
        unit = "Unit 3: Number Theory & Cryptography",
        title = "Q2. Chinese Remainder Theorem (CRT) (10 Marks)",
        question = "Solve the system of linear congruences using the Chinese Remainder Theorem: x ≡ 2 (mod 3), x ≡ 3 (mod 5), x ≡ 2 (mod 7).",
        steps = listOf(
            "\$M = 3\\times 5\\times 7 = 105\$. \$a_1=2, a_2=3, a_3=2\$.",
            "\$M_1 = 35, M_2 = 21, M_3 = 15\$.",
            "Inverses: \$35y_1 \\equiv 1 \\pmod 3 \\implies y_1 = 2\$; \$21y_2 \\equiv 1 \\pmod 5 \\implies y_2 = 1\$; \$15y_3 \\equiv 1 \\pmod 7 \\implies y_3 = 1\$.",
            "\$\$x \\equiv (a_1M_1y_1 + a_2M_2y_2 + a_3M_3y_3) \\pmod{105}\$\$",
            "\$\$x \\equiv (2\\cdot 35\\cdot 2 + 3\\cdot 21\\cdot 1 + 2\\cdot 15\\cdot 1) = 233 \\equiv 23 \\pmod{105}\$\$"
        )
    ),
    ProblemQuestion(
        id = "u3_q3",
        unit = "Unit 3: Number Theory & Cryptography",
        title = "Q3. Modular Inverse & Linear Congruence (10 Marks)",
        question = "Find the modular inverse of 19 modulo 141, and hence solve the linear congruence 19x ≡ 4 (mod 141).",
        steps = listOf(
            "Euclidean algorithm: \$141 = 7(19)+8\$, \$19 = 2(8)+3\$, \$8 = 2(3)+2\$, \$3 = 1(2)+1 \\implies \\gcd(19,141)=1\$.",
            "Back-substitute: \$1 = 3 - 2 = 3 - (8 - 2\\cdot 3) = 3(19) - 7(8) = 52(19) - 7(141)\$.",
            "Therefore \$19^{-1} \\equiv 52 \\pmod{141}\$.",
            "Multiply \$19x \\equiv 4 \\pmod{141}\$ by \$52\$: \$x \\equiv 4\\times 52 = 208 \\equiv 67 \\pmod{141}\$."
        )
    ),
    ProblemQuestion(
        id = "u3_q4",
        unit = "Unit 3: Number Theory & Cryptography",
        title = "Q4. Affine Cipher Encryption & Decryption (10 Marks)",
        question = "Encrypt the plaintext 'MATH' using the affine cipher C ≡ (5P + 8) mod 26 (where A=0, B=1, ..., Z=25). Then derive the decryption function and decrypt the ciphertext back.",
        steps = listOf(
            "Plaintext indices: \$M=12, A=0, T=19, H=7\$.",
            "Encrypt \$C \\equiv (5P+8)\\pmod{26}\$: \$C(12)=16\\ (Q)\$, \$C(0)=8\\ (I)\$, \$C(19)=25\\ (Z)\$, \$C(7)=17\\ (R)\$ \\implies Ciphertext = QIZR.",
            "Inverse of \$5 \\pmod{26}\$: \$5\\times 21 = 105 \\equiv 1 \\pmod{26} \\implies a^{-1} = 21\$.",
            "Decryption function: \$P \\equiv 21(C - 8) \\pmod{26}\$.",
            "Decrypt QIZR: \$P(16)=12\\ (M), P(8)=0\\ (A), P(25)=19\\ (T), P(17)=7\\ (H) \\implies\$ MATH."
        )
    ),
    ProblemQuestion(
        id = "u3_q5",
        unit = "Unit 3: Number Theory & Cryptography",
        title = "Q5. Fermat's Little Theorem Modular Exponentiation (10 Marks)",
        question = "Using Fermat's Little Theorem, find the remainder when 3^2025 is divided by 11, and 7^100 is divided by 13.",
        steps = listOf(
            "By Fermat's Little Theorem, since \$11\$ is prime and \$\\gcd(3,11)=1\$: \$3^{10} \\equiv 1 \\pmod{11}\$.",
            "\$3^{2025} = (3^{10})^{202}\\cdot 3^5 \\equiv 1^{202}\\cdot 243 \\equiv 1 \\pmod{11}\$.",
            "Since \$13\$ is prime and \$\\gcd(7,13)=1\$: \$7^{12} \\equiv 1 \\pmod{13}\$.",
            "\$7^{100} = (7^{12})^8\\cdot 7^4 \\equiv 1^8\\cdot 2401 \\equiv 9 \\pmod{13}\$."
        )
    )
)

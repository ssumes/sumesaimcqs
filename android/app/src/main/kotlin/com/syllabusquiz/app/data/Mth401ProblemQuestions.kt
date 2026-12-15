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
            "Step 1: Initialize distances: d(A)=0, d(B)=∞, d(C)=∞, d(D)=∞, d(E)=∞, d(F)=∞. Unvisited = {A,B,C,D,E,F}.",
            "Step 2: Pick A (d=0). Relax A->B: d(B)=min(∞, 0+4)=4. Relax A->C: d(C)=min(∞, 0+2)=2. Visited={A}.",
            "Step 3: Pick C (d=2). Relax C->B: d(B)=min(4, 2+1)=3. Relax C->D: d(D)=min(∞, 2+8)=10. Relax C->E: d(E)=min(∞, 2+10)=12. Visited={A,C}.",
            "Step 4: Pick B (d=3). Relax B->D: d(D)=min(10, 3+5)=8. Visited={A,C,B}.",
            "Step 5: Pick D (d=8). Relax D->E: d(E)=min(12, 8+2)=10. Relax D->F: d(F)=min(∞, 8+6)=14. Visited={A,C,B,D}.",
            "Step 6: Pick E (d=10). Relax E->F: d(F)=min(14, 10+3)=13. Visited={A,C,B,D,E}.",
            "Step 7: Pick F (d=13). All vertices visited.",
            "Final Answer: A=0, C=2 (A->C), B=3 (A->C->B), D=8 (A->C->B->D), E=10 (A->C->B->D->E), F=13 (A->C->B->D->E->F)."
        )
    ),
    ProblemQuestion(
        id = "u1_q2",
        unit = "Unit 1: Graph Theory I",
        title = "Q2. Graph Isomorphism Verification (10 Marks)",
        question = "Determine whether the two graphs G1 and G2 are isomorphic. G1 has vertices {1,2,3,4,5,6} with edges: (1,2),(2,3),(3,4),(4,5),(5,6),(6,1),(1,4),(2,5),(3,6). G2 has vertices {a,b,c,d,e,f} with edges: (a,b),(b,c),(c,d),(d,e),(e,f),(f,a),(a,d),(b,e),(c,f).",
        steps = listOf(
            "Step 1: Count vertices: |V(G1)| = 6, |V(G2)| = 6 (equal).",
            "Step 2: Count edges: |E(G1)| = 9, |E(G2)| = 9 (equal).",
            "Step 3: Check degree sequence: Every vertex in G1 has degree 3 (3-regular). Every vertex in G2 has degree 3 (3-regular).",
            "Step 4: Define bijection f: V(G1) -> V(G2): f(1)=a, f(2)=b, f(3)=c, f(4)=d, f(5)=e, f(6)=f.",
            "Step 5: Verify adjacency preservation: (1,2)->(a,b), (2,3)->(b,c), (3,4)->(c,d), (4,5)->(d,e), (5,6)->(e,f), (6,1)->(f,a), (1,4)->(a,d), (2,5)->(b,e), (3,6)->(c,f). All 9 edges match.",
            "Final Answer: Yes, G1 and G2 are isomorphic (both are isomorphic to K_{3,3})."
        )
    ),
    ProblemQuestion(
        id = "u1_q3",
        unit = "Unit 1: Graph Theory I",
        title = "Q3. Adjacency Matrix & Walk Counting (10 Marks)",
        question = "For the undirected graph G with vertices {v1,v2,v3,v4} and edges {v1v2, v1v3, v2v3, v2v4, v3v4}, write the adjacency matrix A, incidence matrix M, and find the number of walks of length 2 from v1 to v4 using A^2.",
        steps = listOf(
            "Step 1: Construct Adjacency Matrix A (4x4):",
            "Row 1 (v1): [0, 1, 1, 0]; Row 2 (v2): [1, 0, 1, 1]; Row 3 (v3): [1, 1, 0, 1]; Row 4 (v4): [0, 1, 1, 0].",
            "Step 2: Construct Incidence Matrix M (4x5 for edges e1=v1v2, e2=v1v3, e3=v2v3, e4=v2v4, e5=v3v4):",
            "v1:[1,1,0,0,0], v2:[1,0,1,1,0], v3:[0,1,1,0,1], v4:[0,0,0,1,1].",
            "Step 3: Compute (A^2)[1,4] = dot product of Row 1 and Column 4 of A:",
            "(A^2)[1,4] = (0*0) + (1*1) + (1*1) + (0*0) = 0 + 1 + 1 + 0 = 2.",
            "Final Answer: There are 2 walks of length 2 from v1 to v4 (v1-v2-v4 and v1-v3-v4)."
        )
    ),
    ProblemQuestion(
        id = "u1_q4",
        unit = "Unit 1: Graph Theory I",
        title = "Q4. Special Graphs & Handshaking Lemma (10 Marks)",
        question = "A simple graph G has 10 vertices and is k-regular. If G has 20 edges, find k. Also determine the number of edges in K_8, C_10, W_7, Q_4 (4-cube), and K_{4,5}.",
        steps = listOf(
            "Step 1: By Handshaking Lemma, sum of degrees = 2|E| => 10 * k = 2 * 20 = 40 => k = 4.",
            "Step 2: Edges in K_8 = n(n-1)/2 = 8*7/2 = 28.",
            "Step 3: Edges in C_10 = n = 10.",
            "Step 4: Edges in Wheel graph W_7 (7 outer + 1 center = 8 vertices) = 2*7 = 14.",
            "Step 5: Edges in 4-cube Q_4 = n * 2^(n-1) = 4 * 2^3 = 32.",
            "Step 6: Edges in K_{4,5} = m * n = 4 * 5 = 20.",
            "Final Answer: k=4; |E(K_8)|=28, |E(C_10)|=10, |E(W_7)|=14, |E(Q_4)|=32, |E(K_{4,5})|=20."
        )
    ),
    ProblemQuestion(
        id = "u1_q5",
        unit = "Unit 1: Graph Theory I",
        title = "Q5. Bipartite Graph & Odd Cycle Test (10 Marks)",
        question = "Check whether the graph G with vertices {1,2,3,4,5,6} and edges (1,2),(2,3),(3,4),(4,5),(5,6),(6,1),(1,3) is bipartite. Justify using 2-coloring and odd-cycle theorem.",
        steps = listOf(
            "Step 1: Recall theorem: A graph is bipartite iff it contains no odd-length cycle.",
            "Step 2: Inspect edges (1,2), (2,3), and (1,3).",
            "Step 3: They form a triangle 1-2-3-1 of length 3 (odd).",
            "Step 4: Attempt 2-coloring: Color(1)=Red => Color(2)=Blue => Color(3)=Red. Since edge (1,3) connects two Red vertices, 2-coloring fails.",
            "Final Answer: G is NOT bipartite because it contains an odd cycle (1-2-3-1) of length 3."
        )
    ),

    // ==================== UNIT 2: GRAPH THEORY II ====================
    ProblemQuestion(
        id = "u2_q1",
        unit = "Unit 2: Graph Theory II",
        title = "Q1. Euler's Formula & Planarity Proof (10 Marks)",
        question = "A connected planar graph has 8 vertices and 13 edges. Find the number of regions (faces). Also prove that K_5 is non-planar using Euler's inequality.",
        steps = listOf(
            "Step 1: Euler's formula for connected planar graphs: V - E + F = 2.",
            "Step 2: Substitute V=8, E=13: 8 - 13 + F = 2 => F = 7 regions.",
            "Step 3: For K_5: V = 5, E = 5*4/2 = 10.",
            "Step 4: For any simple connected planar graph with V >= 3, E <= 3V - 6.",
            "Step 5: Check for K_5: 3V - 6 = 3(5) - 6 = 9. Since E = 10 > 9, the inequality fails.",
            "Final Answer: F = 7 regions; K_5 is non-planar."
        )
    ),
    ProblemQuestion(
        id = "u2_q2",
        unit = "Unit 2: Graph Theory II",
        title = "Q2. Kruskal's Minimum Spanning Tree (10 Marks)",
        question = "Find the Minimum Spanning Tree (MST) and its total weight for the graph with vertices {A,B,C,D,E,F} and edges: (A,B,4), (A,C,2), (B,C,1), (B,D,5), (C,D,8), (C,E,10), (D,E,2), (D,F,6), (E,F,3).",
        steps = listOf(
            "Step 1: Sort all edges in ascending order of weight:",
            "(B,C,1), (A,C,2), (D,E,2), (E,F,3), (A,B,4), (B,D,5), (D,F,6), (C,D,8), (C,E,10).",
            "Step 2: Pick (B,C,1) -> no cycle. MST = {(B,C)}.",
            "Step 3: Pick (A,C,2) -> no cycle. MST = {(B,C), (A,C)}.",
            "Step 4: Pick (D,E,2) -> no cycle. MST = {(B,C), (A,C), (D,E)}.",
            "Step 5: Pick (E,F,3) -> no cycle. MST = {(B,C), (A,C), (D,E), (E,F)}.",
            "Step 6: Skip (A,B,4) -> forms cycle A-B-C-A.",
            "Step 7: Pick (B,D,5) -> connects {A,B,C} and {D,E,F}, no cycle. Total edges = 5 = V-1. Stop.",
            "Final Answer: MST edges = {(B,C), (A,C), (D,E), (E,F), (B,D)}; Total Weight = 1+2+2+3+5 = 13."
        )
    ),
    ProblemQuestion(
        id = "u2_q3",
        unit = "Unit 2: Graph Theory II",
        title = "Q3. Graph Coloring & Chromatic Number (10 Marks)",
        question = "Find the chromatic number χ(G) of: (a) Wheel graph W_6 (6 outer vertices + 1 hub), (b) Complete bipartite graph K_{3,4}, (c) Petersen graph.",
        steps = listOf(
            "Step 1: For W_6: Outer cycle C_6 has even length (6), so C_6 needs 2 colors.",
            "Step 2: The center hub is adjacent to all 6 outer vertices, so it needs a 3rd color. Thus χ(W_6) = 3.",
            "Step 3: For K_{3,4}: Every bipartite graph with at least one edge is 2-colorable (one color per partition). Thus χ(K_{3,4}) = 2.",
            "Step 4: For Petersen graph: It has 5-cycles (odd), so χ >= 3. It is 3-regular and not K_4, so by Brooks' theorem χ <= 3. Thus χ(Petersen) = 3.",
            "Final Answer: χ(W_6) = 3, χ(K_{3,4}) = 2, χ(Petersen) = 3."
        )
    ),
    ProblemQuestion(
        id = "u2_q4",
        unit = "Unit 2: Graph Theory II",
        title = "Q4. Infix, Prefix & Postfix Conversion (10 Marks)",
        question = "Convert the infix expression ((A + B) * C - (D - E) ^ (F + G)) into both Prefix (Polish) and Postfix (Reverse Polish) notation.",
        steps = listOf(
            "Step 1: Postfix conversion (left-to-right): (A+B) -> AB+.",
            "Step 2: (A+B)*C -> AB+C*.",
            "Step 3: (D-E)^(F+G) -> DE- FG+ ^.",
            "Step 4: Combine with '-': AB+C* DE-FG+^ -.",
            "Step 5: Prefix conversion: Main operator is '-' -> - * + A B C ^ - D E + F G.",
            "Final Answer: Postfix = AB+C*DE-FG+^- ; Prefix = -*+ABC^-DE+FG."
        )
    ),
    ProblemQuestion(
        id = "u2_q5",
        unit = "Unit 2: Graph Theory II",
        title = "Q5. Rooted Tree & Decision Tree Bounds (10 Marks)",
        question = "A full m-ary tree has m=3 and 25 internal vertices. Find the total number of vertices n and the number of leaves l. Also find the minimum height of a binary decision tree with 100 leaves.",
        steps = listOf(
            "Step 1: For a full m-ary tree with i internal vertices: n = m*i + 1.",
            "Step 2: Substitute m=3, i=25: n = 3(25) + 1 = 76 vertices.",
            "Step 3: Number of leaves l = n - i = 76 - 25 = 51 leaves (or l = (m-1)i + 1 = 2(25)+1 = 51).",
            "Step 4: For a binary decision tree of height h, leaves L <= 2^h => h >= ceil(log2(100)).",
            "Step 5: 2^6 = 64 < 100 <= 128 = 2^7 => h >= 7.",
            "Final Answer: n = 76, l = 51; Minimum height = 7."
        )
    ),

    // ==================== UNIT 3: NUMBER THEORY & CRYPTOGRAPHY ====================
    ProblemQuestion(
        id = "u3_q1",
        unit = "Unit 3: Number Theory & Cryptography",
        title = "Q1. Euclidean Algorithm & Bezout's Identity (10 Marks)",
        question = "Use the Euclidean algorithm to find gcd(1180, 482) and express it as a linear combination 1180x + 482y using Bezout's lemma.",
        steps = listOf(
            "Step 1: 1180 = 2 * 482 + 216.",
            "Step 2: 482 = 2 * 216 + 50.",
            "Step 3: 216 = 4 * 50 + 16.",
            "Step 4: 50 = 3 * 16 + 2.",
            "Step 5: 16 = 8 * 2 + 0 => gcd(1180, 482) = 2.",
            "Step 6: Back-substitute: 2 = 50 - 3(16) = 50 - 3(216 - 4*50) = 13(50) - 3(216).",
            "Step 7: 2 = 13(482 - 2*216) - 3(216) = 13(482) - 29(216).",
            "Step 8: 2 = 13(482) - 29(1180 - 2*482) = -29(1180) + 71(482).",
            "Final Answer: gcd = 2; x = -29, y = 71."
        )
    ),
    ProblemQuestion(
        id = "u3_q2",
        unit = "Unit 3: Number Theory & Cryptography",
        title = "Q2. Chinese Remainder Theorem (CRT) (10 Marks)",
        question = "Solve the system of linear congruences using the Chinese Remainder Theorem: x ≡ 2 (mod 3), x ≡ 3 (mod 5), x ≡ 2 (mod 7).",
        steps = listOf(
            "Step 1: M = 3 * 5 * 7 = 105. a1=2, a2=3, a3=2.",
            "Step 2: M1 = 105/3 = 35; M2 = 105/5 = 21; M3 = 105/7 = 15.",
            "Step 3: Find inverses: 35*y1 ≡ 1 (mod 3) => 2*y1 ≡ 1 (mod 3) => y1 = 2.",
            "Step 4: 21*y2 ≡ 1 (mod 5) => 1*y2 ≡ 1 (mod 5) => y2 = 1.",
            "Step 5: 15*y3 ≡ 1 (mod 7) => 1*y3 ≡ 1 (mod 7) => y3 = 1.",
            "Step 6: x = (a1*M1*y1 + a2*M2*y2 + a3*M3*y3) mod 105 = (2*35*2 + 3*21*1 + 2*15*1) mod 105.",
            "Step 7: x = (140 + 63 + 30) mod 105 = 233 mod 105 = 23.",
            "Final Answer: x ≡ 23 (mod 105)."
        )
    ),
    ProblemQuestion(
        id = "u3_q3",
        unit = "Unit 3: Number Theory & Cryptography",
        title = "Q3. Modular Inverse & Linear Congruence (10 Marks)",
        question = "Find the modular inverse of 19 modulo 141, and hence solve the linear congruence 19x ≡ 4 (mod 141).",
        steps = listOf(
            "Step 1: Apply Euclidean algorithm: 141 = 7 * 19 + 8; 19 = 2 * 8 + 3; 8 = 2 * 3 + 2; 3 = 1 * 2 + 1. gcd(19,141)=1.",
            "Step 2: Back-substitute: 1 = 3 - 2 = 3 - (8 - 2*3) = 3(3) - 8 = 3(19 - 2*8) - 8 = 3(19) - 7(8).",
            "Step 3: 1 = 3(19) - 7(141 - 7*19) = 52(19) - 7(141).",
            "Step 4: Thus 19^(-1) ≡ 52 (mod 141).",
            "Step 5: Multiply 19x ≡ 4 (mod 141) by 52: x ≡ 4 * 52 = 208 ≡ 67 (mod 141).",
            "Final Answer: Inverse = 52; Solution x ≡ 67 (mod 141)."
        )
    ),
    ProblemQuestion(
        id = "u3_q4",
        unit = "Unit 3: Number Theory & Cryptography",
        title = "Q4. Affine Cipher Encryption & Decryption (10 Marks)",
        question = "Encrypt the plaintext 'MATH' using the affine cipher C ≡ (5P + 8) mod 26 (where A=0, B=1, ..., Z=25). Then derive the decryption function and decrypt the ciphertext back.",
        steps = listOf(
            "Step 1: Map 'MATH' to numbers: M=12, A=0, T=19, H=7.",
            "Step 2: Encrypt: C(12) = (5*12+8)%26 = 68%26 = 16 (Q); C(0) = 8 (I); C(19) = (95+8)%26 = 103%26 = 25 (Z); C(7) = 43%26 = 17 (R).",
            "Step 3: Ciphertext = 'QIZR'.",
            "Step 4: Find 5^(-1) mod 26: 5 * 21 = 105 ≡ 1 (mod 26), so a^(-1) = 21.",
            "Step 5: Decryption function: P ≡ 21(C - 8) mod 26.",
            "Step 6: Decrypt 'QIZR': P(16)=21(8)%26=12(M); P(8)=21(0)=0(A); P(25)=21(17)%26=19(T); P(17)=21(9)%26=7(H).",
            "Final Answer: Ciphertext = 'QIZR'; Decryption = P ≡ 21(C - 8) mod 26 -> 'MATH'."
        )
    ),
    ProblemQuestion(
        id = "u3_q5",
        unit = "Unit 3: Number Theory & Cryptography",
        title = "Q5. Fermat's Little Theorem Modular Exponentiation (10 Marks)",
        question = "Using Fermat's Little Theorem, find the remainder when 3^2025 is divided by 11, and 7^100 is divided by 13.",
        steps = listOf(
            "Step 1: Since 11 is prime and gcd(3,11)=1, by Fermat's Little Theorem: 3^10 ≡ 1 (mod 11).",
            "Step 2: Write 2025 = 10 * 202 + 5.",
            "Step 3: 3^2025 = (3^10)^202 * 3^5 ≡ 1^202 * 243 ≡ 243 (mod 11). 243 = 22*11 + 1 => remainder = 1.",
            "Step 4: Since 13 is prime and gcd(7,13)=1: 7^12 ≡ 1 (mod 13).",
            "Step 5: Write 100 = 12 * 8 + 4.",
            "Step 6: 7^100 ≡ (7^12)^8 * 7^4 ≡ 1 * 2401 (mod 13). 2401 = 184*13 + 9 => remainder = 9.",
            "Final Answer: 3^2025 mod 11 = 1; 7^100 mod 13 = 9."
        )
    )
)

using System;
using System.Diagnostics;
using System.IO;
using System.Reflection;
using System.Windows.Forms;

[assembly: AssemblyTitle("Yguana Boxing Club")]
[assembly: AssemblyProduct("Yguana Boxing Club")]
[assembly: AssemblyVersion("1.0.0.0")]

static class Program
{
    [STAThread]
    static void Main()
    {
        try
        {
            string baseDir = Path.GetDirectoryName(Assembly.GetExecutingAssembly().Location);
            string javaw = Path.Combine(baseDir, "runtime", "bin", "javaw.exe");
            if (!File.Exists(javaw))
            {
                javaw = "javaw.exe";
            }

            string jarPath = Path.Combine(baseDir, "app", "YguanaBoxingClub.jar");
            if (!File.Exists(jarPath))
            {
                MessageBox.Show(
                    "No se encontro el archivo del sistema:\n" + jarPath,
                    "Yguana Boxing Club",
                    MessageBoxButtons.OK,
                    MessageBoxIcon.Error);
                return;
            }

            ProcessStartInfo psi = new ProcessStartInfo();
            psi.FileName = javaw;
            psi.Arguments = "-Dsun.java2d.d3d=false -cp \"app\\YguanaBoxingClub.jar;app\\lib\\*\" Run.Clase_principal";
            psi.WorkingDirectory = baseDir;
            psi.UseShellExecute = false;
            psi.CreateNoWindow = true;
            Process.Start(psi);
        }
        catch (Exception ex)
        {
            MessageBox.Show(
                "No se pudo iniciar Yguana Boxing Club:\n" + ex.Message,
                "Yguana Boxing Club",
                MessageBoxButtons.OK,
                MessageBoxIcon.Error);
        }
    }
}
